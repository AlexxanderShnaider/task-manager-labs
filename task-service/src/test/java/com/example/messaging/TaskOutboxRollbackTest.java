package com.example.messaging;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@JdbcTest
@Testcontainers(disabledWithoutDocker = true)
@AutoConfigureTestDatabase(
    replace = AutoConfigureTestDatabase.Replace.NONE
)
@Import({
    TaskEventOutbox.class,
    TaskOutboxRollbackTest.JsonTestConfig.class
})
class TaskOutboxRollbackTest {
    @Container
    static PostgreSQLContainer<?> postgres =
        new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @TestConfiguration
    static class JsonTestConfig {
        @Bean
        ObjectMapper objectMapper() {
            return new ObjectMapper();
        }
    }

    @Autowired TaskEventOutbox outbox;
    @Autowired JdbcTemplate jdbc;
    @Autowired PlatformTransactionManager txManager;

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void rollbackLeavesNoEventToPublish() {
        TransactionTemplate tx = new TransactionTemplate(txManager);

        UUID id = tx.execute(status -> {
            UUID eventId =
                outbox.record("TASK_CREATED", 100L, "Rollback demo");

            status.setRollbackOnly();
            return eventId;
        });

        Integer count = jdbc.queryForObject(
            "SELECT COUNT(*) FROM task_event_outbox WHERE id = ?",
            Integer.class, id
        );

        assertEquals(0, count);
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void committedEventRemainsPendingForPublisher() {
        TransactionTemplate tx = new TransactionTemplate(txManager);

        UUID id = tx.execute(status ->
            outbox.record("TASK_CREATED", 101L, "Commit demo")
        );

        Integer count = jdbc.queryForObject("""
            SELECT COUNT(*) FROM task_event_outbox
            WHERE id = ? AND published_at IS NULL
            """, Integer.class, id);

        assertEquals(1, count);
    }
}
