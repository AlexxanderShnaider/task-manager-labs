package com.example.interservice;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.NOT_FOUND)
public class TaskLookupNotFoundException extends RuntimeException {

    public TaskLookupNotFoundException(long taskId) {
        super("Task with ID " + taskId + " not found");
    }
}
