package com.example.messaging;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

class TaskEventProcessorTest {
    @Test
    void repeatedDeliveryHasNoSecondEffect() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        TaskEventProcessor processor =
            new TaskEventProcessor(jdbc, new ObjectMapper());

        String id = UUID.randomUUID().toString();
        String message = """
            {"eventId":"%s","eventType":"TASK_CREATED",
             "taskId":12,"title":"Example"}
            """.formatted(id);

        when(jdbc.update(anyString(), any(), any(), any(), any()))
            .thenReturn(1, 0);

        assertTrue(processor.process(message));
        assertFalse(processor.process(message));

        verify(jdbc, times(2)).update(
            anyString(),
            eq(UUID.fromString(id)),
            eq("TASK_CREATED"),
            eq(12L),
            eq("Example")
        );
    }

    @Test
    void invalidEventCannotBeStored() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        TaskEventProcessor processor =
            new TaskEventProcessor(jdbc, new ObjectMapper());

        assertThrows(
            IllegalArgumentException.class,
            () -> processor.process("{invalid json")
        );

        verifyNoInteractions(jdbc);
    }
}
