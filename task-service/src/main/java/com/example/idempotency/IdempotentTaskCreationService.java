package com.example.idempotency;

import com.example.dto.TaskDto;
import com.example.service.TaskService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;

@Service
@RequiredArgsConstructor
public class IdempotentTaskCreationService {

    private final TaskService taskService;
    private final JdbcTemplate jdbc;
    private final ObjectMapper mapper;

    @Transactional
    public TaskDto create(String userId, String key, TaskDto request) {
        if (key == null) {
            return taskService.createTask(request);
        }

        if (key.isBlank() || key.length() > 160) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Idempotency-Key must contain 1-160 characters");
        }

        String requestHash = sha256(toJson(request));

        int inserted = jdbc.update("""
                INSERT INTO task_idempotency_records
                    (user_id, idem_key, request_hash)
                VALUES (?, ?, ?)
                ON CONFLICT (user_id, idem_key) DO NOTHING
                """, userId, key, requestHash);

        if (inserted == 0) {
            List<StoredResponse> results = jdbc.query("""
                    SELECT request_hash, response_json::text
                    FROM task_idempotency_records
                    WHERE user_id = ? AND idem_key = ?
                    """,
                    (rs, row) -> new StoredResponse(
                            rs.getString("request_hash"),
                            rs.getString("response_json")),
                    userId, key);

            if (results.isEmpty() || results.get(0).json() == null) {
                throw new IllegalStateException(
                        "Stored idempotency response unavailable");
            }

            StoredResponse saved = results.get(0);

            if (!saved.requestHash().equals(requestHash)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Idempotency-Key was used with different request data");
            }

            return fromJson(saved.json());
        }


        TaskDto created = taskService.createTask(request);

        jdbc.update("""
                UPDATE task_idempotency_records
                SET response_json = CAST(? AS jsonb)
                WHERE user_id = ? AND idem_key = ?
                """, toJson(created), userId, key);

        return created;
    }

    private String toJson(TaskDto dto) {
        try {
            return mapper.writeValueAsString(dto);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException(
                    "Failed to serialize task", ex);
        }
    }

    private TaskDto fromJson(String json) {
        try {
            return mapper.readValue(json, TaskDto.class);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException(
                    "Failed to read cached task", ex);
        }
    }

    private String sha256(String value) {
        try {
            byte[] bytes = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));

            return HexFormat.of().formatHex(bytes);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private record StoredResponse(
            String requestHash,
            String json
    ) {}
}
