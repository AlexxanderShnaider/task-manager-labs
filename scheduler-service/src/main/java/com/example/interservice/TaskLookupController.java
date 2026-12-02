package com.example.interservice;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/interservice/tasks")
public class TaskLookupController {

    private final TaskLookupFacade facade;

    public TaskLookupController(TaskLookupFacade facade) {
        this.facade = facade;
    }

    @GetMapping("/statistics")
    public TaskStatistics statistics() {
        return facade.getStatistics();
    }

    @GetMapping("/{taskId}")
    public TaskInfo task(@PathVariable long taskId) {
        return facade.getTask(taskId);
    }

    @GetMapping("/{taskId}/completion")
    public CompletionResponse completion(@PathVariable long taskId) {
        return new CompletionResponse(facade.isCompleted(taskId));
    }

    public record CompletionResponse(boolean completed) {}
}
