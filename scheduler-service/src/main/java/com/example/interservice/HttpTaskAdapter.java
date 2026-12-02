package com.example.interservice;

import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;

public class HttpTaskAdapter implements TaskPorts.Adapter {

    private final TaskHttpApi client;

    public HttpTaskAdapter(TaskHttpApi client) {
        this.client = client;
    }

    @Override
    public TaskInfo getTask(long taskId) {
        try {
            return client.getTask(taskId);
        } catch (HttpClientErrorException.NotFound ex) {
            throw new TaskLookupExceptions.NotFound(
                    "Task " + taskId + " not found");
        } catch (RestClientException ex) {
            throw new TaskLookupExceptions.Unavailable(
                    "Task Service unavailable via HTTP");
        }
    }

    @Override
    public boolean isCompleted(long taskId) {
        try {
            return client.getCompletion(taskId).completed();
        } catch (HttpClientErrorException.NotFound ex) {
            throw new TaskLookupExceptions.NotFound(
                    "Task " + taskId + " not found");
        } catch (RestClientException ex) {
            throw new TaskLookupExceptions.Unavailable(
                    "Task Service unavailable via HTTP");
        }
    }

    @Override
    public TaskStatistics getStatistics() {
        try {
            return client.getStatistics();
        } catch (HttpClientErrorException.NotFound ex) {
            throw new TaskLookupExceptions.NotFound(
                    "Statistics not found");
        } catch (RestClientException ex) {
            throw new TaskLookupExceptions.Unavailable(
                    "Task Service unavailable via HTTP");
        }
    }
}
