package com.example.messaging;

import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@RequiredArgsConstructor
public class TaskOutboxPublisher {
    private final JdbcTemplate jdbc;
    private final RabbitTemplate rabbit;

    private record Pending(UUID id, String type, String payload) {}

    @Scheduled(fixedDelayString = "${app.outbox.poll-interval-ms:1000}")
    @Transactional
    public void publishPending() {
        List<Pending> events = jdbc.query("""
                SELECT id, event_type, payload::text AS payload
                FROM task_event_outbox
                WHERE published_at IS NULL
                ORDER BY created_at, id
                LIMIT 20
                FOR UPDATE SKIP LOCKED
                """, (rs, row) -> new Pending(
                    rs.getObject("id", UUID.class),
                    rs.getString("event_type"),
                    rs.getString("payload")
                ));

        for (Pending event : events) {
            try {
                CorrelationData correlation =
                    new CorrelationData(event.id().toString());

                rabbit.convertAndSend(
                    TaskMessagingConfig.EXCHANGE,
                    "tasks." + event.type().toLowerCase(Locale.ROOT),
                    event.payload(),
                    correlation
                );

                var confirm = correlation.getFuture()
                        .get(5, TimeUnit.SECONDS);

                if (!confirm.isAck() || correlation.getReturned() != null) {
                    throw new IllegalStateException("Message not confirmed");
                }

                jdbc.update("""
                    UPDATE task_event_outbox
                    SET published_at = CURRENT_TIMESTAMP
                    WHERE id = ?
                    """, event.id());

                log.info("Published {}: {}", event.type(), event.id());
            } catch (Exception e) {
                if (e instanceof InterruptedException) {
                    Thread.currentThread().interrupt();
                }
                log.warn("Event {} remains pending: {}",
                        event.id(), e.getMessage());
                break;
            }
        }
    }
}
