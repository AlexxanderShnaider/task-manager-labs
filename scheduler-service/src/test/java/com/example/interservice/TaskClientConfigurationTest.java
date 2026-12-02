package com.example.interservice;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.junit.jupiter.api.Assertions.*;

class TaskClientConfigurationTest {

    private final ApplicationContextRunner runner =
            new ApplicationContextRunner()
                    .withUserConfiguration(TaskClientConfiguration.class);

    @Test
    void httpTransportSelectsHttpAdapter() {
        runner.withPropertyValues(
                "app.task-client.transport=http"
        ).run(context -> {
            assertNull(context.getStartupFailure());

            assertInstanceOf(
                    HttpTaskAdapter.class,
                    context.getBean(TaskPorts.Adapter.class));
        });
    }

    @Test
    void grpcTransportSelectsGrpcAdapter() {
        runner.withPropertyValues(
                "app.task-client.transport=grpc"
        ).run(context -> {
            assertNull(context.getStartupFailure());

            assertInstanceOf(
                    GrpcTaskAdapter.class,
                    context.getBean(TaskPorts.Adapter.class));
        });
    }

    @Test
    void unknownTransportFailsApplicationStartup() {
        runner.withPropertyValues(
                "app.task-client.transport=invalid"
        ).run(context -> {
            Throwable failure = context.getStartupFailure();

            assertNotNull(failure);

            Throwable rootCause = failure;
            while (rootCause.getCause() != null) {
                rootCause = rootCause.getCause();
            }

            assertInstanceOf(
                    IllegalArgumentException.class, rootCause);

            assertTrue(rootCause.getMessage().contains(
                    "Unsupported task-client transport"));
        });
    }

    @Test
    void invalidTimeoutFailsApplicationStartup() {
        runner.withPropertyValues(
                "app.task-client.transport=http",
                "app.task-client.http.read-timeout-ms=0"
        ).run(context -> {
            assertNotNull(context.getStartupFailure());
        });
    }
}
