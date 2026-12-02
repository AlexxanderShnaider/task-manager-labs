package com.example.idempotency;

import com.example.dto.TaskDto;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/tasks")
public class IdempotentTaskController {

    private final IdempotentTaskCreationService service;

    @PostMapping("/idempotent")
    public ResponseEntity<TaskDto> create(
            @RequestHeader(
                    value = "Idempotency-Key",
                    required = false
            ) String key,
            @Valid @RequestBody TaskDto request,
            Authentication authentication) {

        if (authentication == null) {
            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .build();
        }

        TaskDto task = service.create(
                authentication.getName(),
                key,
                request
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(task);
    }
}
