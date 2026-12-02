package com.example.interservice;

import org.springframework.stereotype.Service;

@Service
public class TaskLookupFacade {

    private final TaskPorts.Details details;
    private final TaskPorts.Completion completion;
    private final TaskPorts.Statistics statistics;

    public TaskLookupFacade(
            TaskPorts.Details details,
            TaskPorts.Completion completion,
            TaskPorts.Statistics statistics) {

        this.details = details;
        this.completion = completion;
        this.statistics = statistics;
    }

    public TaskInfo getTask(long id) {
        return details.getTask(id);
    }

    public boolean isCompleted(long id) {
        return completion.isCompleted(id);
    }

    public TaskStatistics getStatistics() {
        return statistics.getStatistics();
    }
}
