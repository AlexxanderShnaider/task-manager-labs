package com.example.interservice;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/interservice/tasks")
public class TaskLookupController {

    private final TaskLookupService taskLookupService;

    @GetMapping("/statistics")
    public TaskLookupService.TaskStatistics getStatistics() {
        return taskLookupService.getStatistics();
    }

    @GetMapping("/{taskId}")
    public TaskLookupService.TaskInfo getTask(
            @PathVariable long taskId) {

        return taskLookupService.getTask(taskId);
    }

    @GetMapping("/{taskId}/completion")
    public CompletionResponse getCompletion(
            @PathVariable long taskId) {

        return new CompletionResponse(
                taskLookupService.isCompleted(taskId)
        );
    }

    public record CompletionResponse(boolean completed) {}
}
