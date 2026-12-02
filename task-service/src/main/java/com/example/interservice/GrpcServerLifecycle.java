package com.example.interservice;

import io.grpc.Server;
import io.grpc.netty.shaded.io.grpc.netty.NettyServerBuilder;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

@Component
@RequiredArgsConstructor
@ConditionalOnProperty(
        prefix = "app.grpc.server",
        name = "enabled",
        havingValue = "true"
)
public class GrpcServerLifecycle implements SmartLifecycle {

    private static final Logger log =
            LoggerFactory.getLogger(GrpcServerLifecycle.class);

    private final TaskLookupGrpcService grpcService;

    @Value("${app.grpc.server.port:9090}")
    private int port;

    private volatile Server server;

    @Override
    public synchronized void start() {
        if (isRunning()) {
            return;
        }

        try {
            server = NettyServerBuilder.forPort(port)
                    .addService(grpcService)
                    .build()
                    .start();

            log.info("Task lookup gRPC server started on port {}", port);

        } catch (IOException ex) {
            throw new IllegalStateException(
                    "Cannot start gRPC server on port " + port, ex
            );
        }
    }

    @Override
    public synchronized void stop() {
        Server current = server;

        if (current == null) {
            return;
        }

        current.shutdown();

        try {
            if (!current.awaitTermination(5, TimeUnit.SECONDS)) {
                current.shutdownNow();
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            current.shutdownNow();
        } finally {
            server = null;
        }
    }

    @Override
    public void stop(Runnable callback) {
        try {
            stop();
        } finally {
            callback.run();
        }
    }

    @Override
    public boolean isRunning() {
        return server != null && !server.isShutdown();
    }
}
