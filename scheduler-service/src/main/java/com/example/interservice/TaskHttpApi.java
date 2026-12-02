package com.example.interservice;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;

@HttpExchange("/api/interservice/tasks")
public interface TaskHttpApi {

    @GetExchange("/{taskId}")
    TaskInfo getTask(@PathVariable("taskId") long taskId);

    @GetExchange("/{taskId}/completion")
    CompletionResponse getCompletion(@PathVariable("taskId") long taskId);

    @GetExchange("/statistics")
    TaskStatistics getStatistics();

    record CompletionResponse(boolean completed) {}
}
