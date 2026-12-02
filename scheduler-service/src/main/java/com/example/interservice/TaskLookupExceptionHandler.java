package com.example.interservice;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice
public class TaskLookupExceptionHandler {

    @ExceptionHandler(TaskLookupExceptions.NotFound.class)
    public ResponseEntity<Map<String, String>> notFound(
            TaskLookupExceptions.NotFound ex) {

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(
                Map.of("error", "TASK_NOT_FOUND",
                       "message", ex.getMessage()));
    }

    @ExceptionHandler(TaskLookupExceptions.Unavailable.class)
    public ResponseEntity<Map<String, String>> unavailable(
            TaskLookupExceptions.Unavailable ex) {

        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(
                Map.of("error", "TASK_SERVICE_UNAVAILABLE",
                       "message", ex.getMessage()));
    }

    @ExceptionHandler(TaskLookupExceptions.CircuitOpen.class)
    public ResponseEntity<Map<String, String>> circuitOpen(
            TaskLookupExceptions.CircuitOpen ex) {

        return ResponseEntity
                .status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of(
                        "error", "TASK_CIRCUIT_OPEN",
                        "message", ex.getMessage()));
    }
}
