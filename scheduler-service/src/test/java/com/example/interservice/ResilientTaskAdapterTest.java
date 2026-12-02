package com.example.interservice;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.springboot3.circuitbreaker.autoconfigure.CircuitBreakerAutoConfiguration;
import io.github.resilience4j.springboot3.retry.autoconfigure.RetryAutoConfiguration;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.aop.AopAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ResilientTaskAdapterTest {

    private final ApplicationContextRunner runner =
            new ApplicationContextRunner()
                    .withConfiguration(AutoConfigurations.of(
                            AopAutoConfiguration.class,
                            RetryAutoConfiguration.class,
                            CircuitBreakerAutoConfiguration.class))
                    .withUserConfiguration(TestConfiguration.class)
                    .withPropertyValues(
                            "resilience4j.retry.retryAspectOrder=2",
                            "resilience4j.circuitbreaker.circuitBreakerAspectOrder=1",
                            "resilience4j.retry.instances.taskLookup.maxAttempts=3",
                            "resilience4j.retry.instances.taskLookup.waitDuration=1ms",
                            "resilience4j.retry.instances.taskLookup.retryExceptions[0]="
                                    + "com.example.interservice.TaskLookupExceptions$Unavailable",
                            "resilience4j.retry.instances.taskLookup.ignoreExceptions[0]="
                                    + "com.example.interservice.TaskLookupExceptions$NotFound",
                            "resilience4j.circuitbreaker.instances.taskLookup.slidingWindowSize=2",
                            "resilience4j.circuitbreaker.instances.taskLookup.minimumNumberOfCalls=2",
                            "resilience4j.circuitbreaker.instances.taskLookup.failureRateThreshold=50",
                            "resilience4j.circuitbreaker.instances.taskLookup.waitDurationInOpenState=60s",
                            "resilience4j.circuitbreaker.instances.taskLookup.recordExceptions[0]="
                                    + "com.example.interservice.TaskLookupExceptions$Unavailable",
                            "resilience4j.circuitbreaker.instances.taskLookup.ignoreExceptions[0]="
                                    + "com.example.interservice.TaskLookupExceptions$NotFound"
                    );

    @Configuration(proxyBeanMethods = false)
    @Import(ResilientTaskAdapter.class)
    static class TestConfiguration {

        @Bean("taskRemoteAdapter")
        TaskPorts.Adapter taskRemoteAdapter() {
            return mock(TaskPorts.Adapter.class);
        }
    }

    @Test
    void temporarilyUnavailableServiceIsRetriedThreeTimes() {
        runner.run(context -> {
            assertNull(context.getStartupFailure());

            var delegate = context.getBean(
                    "taskRemoteAdapter", TaskPorts.Adapter.class);

            var client = context.getBean(
                    ResilientTaskAdapter.class);

            when(delegate.getStatistics()).thenThrow(
                    new TaskLookupExceptions.Unavailable("down"));

            assertThrows(
                    TaskLookupExceptions.Unavailable.class,
                    client::getStatistics);

            verify(delegate, times(3)).getStatistics();
        });
    }

    @Test
    void retryCanRecoverFromTemporaryFailure() {
        runner.run(context -> {
            assertNull(context.getStartupFailure());

            var delegate = context.getBean(
                    "taskRemoteAdapter", TaskPorts.Adapter.class);

            var client = context.getBean(
                    ResilientTaskAdapter.class);

            TaskStatistics expected =
                    new TaskStatistics(8, 2, 6);

            when(delegate.getStatistics())
                    .thenThrow(
                            new TaskLookupExceptions.Unavailable(
                                    "temporary"))
                    .thenReturn(expected);

            assertEquals(expected, client.getStatistics());

            verify(delegate, times(2)).getStatistics();
        });
    }

    @Test
    void missingTaskIsNotRetriedAndDoesNotOpenCircuit() {
        runner.run(context -> {
            assertNull(context.getStartupFailure());

            var delegate = context.getBean(
                    "taskRemoteAdapter", TaskPorts.Adapter.class);

            var client = context.getBean(
                    ResilientTaskAdapter.class);

            when(delegate.getTask(999L)).thenThrow(
                    new TaskLookupExceptions.NotFound("missing"));

            assertThrows(
                    TaskLookupExceptions.NotFound.class,
                    () -> client.getTask(999L));

            verify(delegate, times(1)).getTask(999L);

            assertEquals(
                    CircuitBreaker.State.CLOSED,
                    context.getBean(CircuitBreakerRegistry.class)
                            .circuitBreaker("taskLookup")
                            .getState());
        });
    }

    @Test
    void circuitOpensAndRejectsFurtherRequestsWithoutCallingDelegate() {
        runner.run(context -> {
            assertNull(context.getStartupFailure());

            var delegate = context.getBean(
                    "taskRemoteAdapter", TaskPorts.Adapter.class);

            var client = context.getBean(
                    ResilientTaskAdapter.class);

            when(delegate.getStatistics()).thenThrow(
                    new TaskLookupExceptions.Unavailable("offline"));

            assertThrows(
                    TaskLookupExceptions.Unavailable.class,
                    client::getStatistics);

            assertThrows(
                    TaskLookupExceptions.Unavailable.class,
                    client::getStatistics);

            assertEquals(
                    CircuitBreaker.State.OPEN,
                    context.getBean(CircuitBreakerRegistry.class)
                            .circuitBreaker("taskLookup")
                            .getState());

            assertThrows(
                    TaskLookupExceptions.CircuitOpen.class,
                    client::getStatistics);

            verify(delegate, times(6)).getStatistics();
        });
    }

    @Test
    void allThreeOperationsWorkThroughDecoratedAdapter() {
        runner.run(context -> {
            assertNull(context.getStartupFailure());

            var delegate = context.getBean(
                    "taskRemoteAdapter", TaskPorts.Adapter.class);

            var client = context.getBean(
                    ResilientTaskAdapter.class);

            TaskInfo task = new TaskInfo(7, "demo", true);
            TaskStatistics stats = new TaskStatistics(8, 2, 6);

            when(delegate.getTask(7L)).thenReturn(task);
            when(delegate.isCompleted(7L)).thenReturn(true);
            when(delegate.getStatistics()).thenReturn(stats);

            assertEquals(task, client.getTask(7L));
            assertTrue(client.isCompleted(7L));
            assertEquals(stats, client.getStatistics());

            verify(delegate, times(1)).getTask(7L);
            verify(delegate, times(1)).isCompleted(7L);
            verify(delegate, times(1)).getStatistics();
        });
    }
}
