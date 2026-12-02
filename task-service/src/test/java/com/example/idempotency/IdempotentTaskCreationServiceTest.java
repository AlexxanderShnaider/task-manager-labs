package com.example.idempotency;

import com.example.dto.TaskDto;
import com.example.service.TaskService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@Testcontainers
class IdempotentTaskCreationServiceTest {

    @Container
    static final PostgreSQLContainer<?> postgres =
            new PostgreSQLContainer<>("postgres:16-alpine");

    private JdbcTemplate jdbc;
    private TransactionTemplate transactions;
    private TaskService tasks;
    private IdempotentTaskCreationService service;

    @BeforeEach
    void prepareDatabase() {
        var dataSource = new DriverManagerDataSource(
                postgres.getJdbcUrl(),
                postgres.getUsername(),
                postgres.getPassword());

        jdbc = new JdbcTemplate(dataSource);
        transactions = new TransactionTemplate(
                new DataSourceTransactionManager(dataSource));

        tasks = mock(TaskService.class);

        service = new IdempotentTaskCreationService(
                tasks, jdbc, new ObjectMapper());

        jdbc.execute("""
                CREATE TABLE IF NOT EXISTS task_idempotency_records (
                    user_id VARCHAR(255) NOT NULL,
                    idem_key VARCHAR(160) NOT NULL,
                    request_hash VARCHAR(64) NOT NULL,
                    response_json JSONB,
                    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    CONSTRAINT uq_task_idempotency_user_key
                        UNIQUE (user_id, idem_key)
                )
                """);

        jdbc.execute("TRUNCATE task_idempotency_records");
    }

    private TaskDto request() {
        return new TaskDto(null, "Lab 10 task", "test", false);
    }

    private TaskDto created(long id) {
        return new TaskDto(id, "Lab 10 task", "test", false);
    }

    private TaskDto create(String user, String key, TaskDto body) {
        return transactions.execute(
                status -> service.create(user, key, body));
    }

    private int storedRows() {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM task_idempotency_records",
                Integer.class);
    }

    @Test
    void repeatedRequestReturnsSameTaskWithoutCreatingAgain() {
        when(tasks.createTask(any(TaskDto.class)))
                .thenReturn(created(101));

        TaskDto first = create("alice", "key-1", request());
        TaskDto repeated = create("alice", "key-1", request());

        assertEquals(101L, first.getId());
        assertEquals(first, repeated);
        assertEquals(1, storedRows());

        verify(tasks, times(1))
                .createTask(any(TaskDto.class));
    }

    @Test
    void sameKeyDifferentBodyReturnsConflict() {
        when(tasks.createTask(any(TaskDto.class)))
                .thenReturn(created(102));

        create("alice", "key-2", request());

        TaskDto changed = new TaskDto(
                null, "Changed title", "test", false);

        ResponseStatusException ex =
                assertThrows(ResponseStatusException.class,
                        () -> create("alice", "key-2", changed));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        assertEquals(1, storedRows());

        verify(tasks, times(1))
                .createTask(any(TaskDto.class));
    }

    @Test
    void sameKeyFromDifferentUsersCreatesTwoIndependentTasks() {
        when(tasks.createTask(any(TaskDto.class)))
                .thenReturn(created(103), created(104));

        TaskDto first = create("alice", "shared-key", request());
        TaskDto second = create("bob", "shared-key", request());

        assertEquals(103L, first.getId());
        assertEquals(104L, second.getId());
        assertEquals(2, storedRows());

        verify(tasks, times(2))
                .createTask(any(TaskDto.class));
    }

    @Test
    void missingKeyPreservesOrdinaryCreationBehavior() {
        when(tasks.createTask(any(TaskDto.class)))
                .thenReturn(created(105), created(106));

        assertEquals(
                105L, create("alice", null, request()).getId());

        assertEquals(
                106L, create("alice", null, request()).getId());

        assertEquals(0, storedRows());

        verify(tasks, times(2))
                .createTask(any(TaskDto.class));
    }

    @Test
    void failedCreationRollsBackKeyAndAllowsRetry() {
        when(tasks.createTask(any(TaskDto.class)))
                .thenThrow(new IllegalStateException(
                        "Temporary server failure"))
                .thenReturn(created(107));

        assertThrows(IllegalStateException.class,
                () -> create("alice", "retry-key", request()));

        assertEquals(0, storedRows(),
                "Failed operation must not cache the key");

        TaskDto success = create(
                "alice", "retry-key", request());

        assertEquals(107L, success.getId());
        assertEquals(1, storedRows());

        verify(tasks, times(2))
                .createTask(any(TaskDto.class));
    }

    @Test
    void invalidKeysAreRejectedBeforeDatabaseWrite() {
        assertEquals(
                HttpStatus.BAD_REQUEST,
                assertThrows(ResponseStatusException.class,
                        () -> create("alice", "   ", request()))
                        .getStatusCode());

        assertEquals(
                HttpStatus.BAD_REQUEST,
                assertThrows(ResponseStatusException.class,
                        () -> create(
                                "alice", "x".repeat(161), request()))
                        .getStatusCode());

        assertEquals(0, storedRows());
        verifyNoInteractions(tasks);
    }
}
