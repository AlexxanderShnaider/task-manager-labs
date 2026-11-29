package com.example.controller;

import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/tasks/events")
@RequiredArgsConstructor
public class TaskEventsController {
    private final JdbcTemplate jdbc;

    @GetMapping
    public List<Map<String, Object>> recentEvents() {
        return jdbc.queryForList("""
            SELECT event_id::text AS event_id,
                   event_type, task_id, task_title, processed_at
            FROM task_event_receipts
            ORDER BY processed_at DESC, event_id
            LIMIT 100
            """);
    }
}
