package com.example.messaging;

import com.example.entity.Task;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class TaskEventOutbox {
    private final JdbcTemplate jdbc;
    private final ObjectMapper mapper;

    public UUID record(String type, Task task) {
        return record(type, task.getId(), task.getTitle());
    }

    public UUID record(String type, Long taskId, String title) {
        UUID id = UUID.randomUUID();

        ObjectNode event = mapper.createObjectNode();
        event.put("eventId", id.toString());
        event.put("eventType", type);
        event.put("taskId", taskId);
        event.put("title", title);
        event.put("createdAt", Instant.now().toString());

        try {
            String json = mapper.writeValueAsString(event);

            jdbc.update("""
                    INSERT INTO task_event_outbox
                        (id, event_type, task_id, payload)
                    VALUES (?, ?, ?, CAST(? AS jsonb))
                    """, id, type, taskId, json);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Event serialization failed", e);
        }

        return id;
    }
}
