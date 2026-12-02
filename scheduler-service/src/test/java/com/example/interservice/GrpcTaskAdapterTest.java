package com.example.interservice;

import com.example.contracts.grpc.CompletionReply;
import com.example.contracts.grpc.StatisticsReply;
import com.example.contracts.grpc.StatisticsRequest;
import com.example.contracts.grpc.TaskIdRequest;
import com.example.contracts.grpc.TaskLookupGrpc;
import com.example.contracts.grpc.TaskReply;
import io.grpc.Server;
import io.grpc.ServerBuilder;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class GrpcTaskAdapterTest {

    private Server server;
    private GrpcTaskAdapter adapter;

    @BeforeEach
    void setUp() throws IOException {
        server = ServerBuilder.forPort(0)
                .addService(new FakeTaskGrpcService())
                .build()
                .start();

        adapter = new GrpcTaskAdapter(
                "127.0.0.1:" + server.getPort(), 2000);
    }

    @Test
    void grpcReturnsTaskDetails() {
        TaskInfo task = adapter.getTask(42);

        assertEquals(42, task.id());
        assertEquals("Lab 9", task.title());
        assertTrue(task.completed());
    }

    @Test
    void grpcReturnsCompletionStatus() {
        assertTrue(adapter.isCompleted(42));
    }

    @Test
    void grpcReturnsStatistics() {
        TaskStatistics stats = adapter.getStatistics();

        assertEquals(10, stats.total());
        assertEquals(4, stats.completed());
        assertEquals(6, stats.pending());
    }

    @Test
    void grpcNotFoundBecomesDomainNotFound() {
        assertThrows(
                TaskLookupExceptions.NotFound.class,
                () -> adapter.getTask(404)
        );
    }

    @Test
    void grpcInternalErrorBecomesDomainUnavailable() {
        assertThrows(
                TaskLookupExceptions.Unavailable.class,
                () -> adapter.getTask(500)
        );
    }

    @Test
    void grpcDeadlineBecomesDomainUnavailable() {
        GrpcTaskAdapter shortDeadline = new GrpcTaskAdapter(
                "127.0.0.1:" + server.getPort(), 80);

        try {
            assertThrows(
                    TaskLookupExceptions.Unavailable.class,
                    () -> shortDeadline.getTask(77)
            );
        } finally {
            shortDeadline.close();
        }
    }

    @Test
    void stoppedGrpcServerBecomesDomainUnavailable()
            throws InterruptedException {

        server.shutdownNow();
        server.awaitTermination(2, TimeUnit.SECONDS);

        assertThrows(
                TaskLookupExceptions.Unavailable.class,
                () -> adapter.getTask(42)
        );
    }

    @AfterEach
    void tearDown() throws InterruptedException {
        if (adapter != null) {
            adapter.close();
        }

        if (server != null) {
            server.shutdownNow();
            server.awaitTermination(2, TimeUnit.SECONDS);
        }
    }

    private static class FakeTaskGrpcService
            extends TaskLookupGrpc.TaskLookupImplBase {

        @Override
        public void getTask(
                TaskIdRequest request,
                StreamObserver<TaskReply> observer) {

            long id = request.getTaskId();

            if (id == 404) {
                observer.onError(Status.NOT_FOUND
                        .withDescription("Task not found")
                        .asRuntimeException());
                return;
            }

            if (id == 500) {
                observer.onError(Status.INTERNAL
                        .withDescription("Server failure")
                        .asRuntimeException());
                return;
            }

            if (id == 77) {
                try {
                    Thread.sleep(600);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    observer.onError(Status.CANCELLED.asRuntimeException());
                    return;
                }
            }

            observer.onNext(TaskReply.newBuilder()
                    .setId(id)
                    .setTitle("Lab 9")
                    .setCompleted(true)
                    .build());

            observer.onCompleted();
        }

        @Override
        public void getCompletion(
                TaskIdRequest request,
                StreamObserver<CompletionReply> observer) {

            observer.onNext(CompletionReply.newBuilder()
                    .setCompleted(true)
                    .build());

            observer.onCompleted();
        }

        @Override
        public void getStatistics(
                StatisticsRequest request,
                StreamObserver<StatisticsReply> observer) {

            observer.onNext(StatisticsReply.newBuilder()
                    .setTotal(10)
                    .setCompleted(4)
                    .setPending(6)
                    .build());

            observer.onCompleted();
        }
    }
}
