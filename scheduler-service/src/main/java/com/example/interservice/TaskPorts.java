package com.example.interservice;

public interface TaskPorts {

    interface Details {
        TaskInfo getTask(long taskId);
    }

    interface Completion {
        boolean isCompleted(long taskId);
    }

    interface Statistics {
        TaskStatistics getStatistics();
    }

    interface Adapter extends Details, Completion, Statistics, AutoCloseable {
        @Override
        default void close() {}
    }
}
