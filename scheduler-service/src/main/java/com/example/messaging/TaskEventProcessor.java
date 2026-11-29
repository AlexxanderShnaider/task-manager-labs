package com.example.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class TaskEventProcessor {
    private static final Set<String> TYPES = Set.of(
        "TASK_CREATED", "TASK_UPDATED", "TASK_DELETED"
    );

    private final JdbcTemplate jdbc;
    private final ObjectMapper mapper;

    @Transactional
    public boolean process(String json) {
        try {
            JsonNode event = mapper.readTree(json);

            UUID id = UUID.fromString(event.path("eventId").asText());
            String type = event.path("eventType").asText();
            long taskId = event.path("taskId").asLong(-1);

            String title = event.path("title").isNull()
                    ? null
                    : event.path("title").asText(null);

            if (!TYPES.contains(type) || taskId <= 0) {
                throw new IllegalArgumentException("Invalid task event");
            }

            int inserted = jdbc.update("""
                INSERT INTO task_event_receipts
                    (event_id, event_type, task_id, task_title)
                VALUES (?, ?, ?, ?)
                ON CONFLICT (event_id) DO NOTHING
                """, id, type, taskId, title);

            if (inserted == 1) {
                log.info("Processed {} for task {}", type, taskId);
            } else {
                log.info("Duplicate event ignored: {}", id);
            }

            return inserted == 1;
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Invalid event JSON", e);
        }
    }
}
