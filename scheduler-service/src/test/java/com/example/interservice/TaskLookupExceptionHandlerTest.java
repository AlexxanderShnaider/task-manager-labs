package com.example.interservice;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TaskLookupExceptionHandlerTest {

    private final TaskLookupExceptionHandler handler =
            new TaskLookupExceptionHandler();

    @Test
    void notFoundReturns404() {
        var response = handler.notFound(
                new TaskLookupExceptions.NotFound("Task missing"));

        assertEquals(404, response.getStatusCode().value());
        assertEquals(
                "TASK_NOT_FOUND",
                response.getBody().get("error"));
    }

    @Test
    void unavailableReturns503() {
        var response = handler.unavailable(
                new TaskLookupExceptions.Unavailable("Service down"));

        assertEquals(503, response.getStatusCode().value());
        assertEquals(
                "TASK_SERVICE_UNAVAILABLE",
                response.getBody().get("error"));
    }
}
