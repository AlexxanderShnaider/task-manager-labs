package com.example.interservice;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

@Component
@Primary
public class ResilientTaskAdapter implements TaskPorts.Adapter {

    private final TaskPorts.Adapter delegate;

    public ResilientTaskAdapter(
            @Qualifier("taskRemoteAdapter") TaskPorts.Adapter delegate) {
        this.delegate = delegate;
    }

    @Override
    @CircuitBreaker(
            name = "taskLookup",
            fallbackMethod = "getTaskFallback")
    @Retry(name = "taskLookup")
    public TaskInfo getTask(long taskId) {
        return delegate.getTask(taskId);
    }

    @Override
    @CircuitBreaker(
            name = "taskLookup",
            fallbackMethod = "completionFallback")
    @Retry(name = "taskLookup")
    public boolean isCompleted(long taskId) {
        return delegate.isCompleted(taskId);
    }

    @Override
    @CircuitBreaker(
            name = "taskLookup",
            fallbackMethod = "statisticsFallback")
    @Retry(name = "taskLookup")
    public TaskStatistics getStatistics() {
        return delegate.getStatistics();
    }

    private TaskInfo getTaskFallback(
            long taskId,
            CallNotPermittedException exception) {

        throw circuitOpen();
    }

    private boolean completionFallback(
            long taskId,
            CallNotPermittedException exception) {

        throw circuitOpen();
    }

    private TaskStatistics statisticsFallback(
            CallNotPermittedException exception) {

        throw circuitOpen();
    }

    private TaskLookupExceptions.CircuitOpen circuitOpen() {
        return new TaskLookupExceptions.CircuitOpen(
                "Task Service circuit breaker is OPEN; "
                + "requests are temporarily blocked");
    }
}
