package com.example.interservice;

import com.example.contracts.grpc.StatisticsRequest;
import com.example.contracts.grpc.TaskIdRequest;
import com.example.contracts.grpc.TaskLookupGrpc;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;

import java.util.concurrent.TimeUnit;

public class GrpcTaskAdapter implements TaskPorts.Adapter {

    private final ManagedChannel channel;
    private final TaskLookupGrpc.TaskLookupBlockingStub stub;
    private final long deadlineMs;

    public GrpcTaskAdapter(String target, long deadlineMs) {
        this.channel = ManagedChannelBuilder
                .forTarget(target)
                .usePlaintext()
                .build();

        this.stub = TaskLookupGrpc.newBlockingStub(channel);
        this.deadlineMs = deadlineMs;
    }

    private TaskLookupGrpc.TaskLookupBlockingStub client() {
        return stub.withDeadlineAfter(
                deadlineMs, TimeUnit.MILLISECONDS);
    }

    @Override
    public TaskInfo getTask(long taskId) {
        try {
            var response = client().getTask(
                    TaskIdRequest.newBuilder()
                            .setTaskId(taskId)
                            .build());

            return new TaskInfo(
                    response.getId(),
                    response.getTitle(),
                    response.getCompleted());

        } catch (StatusRuntimeException ex) {
            throw translate(ex);
        }
    }

    @Override
    public boolean isCompleted(long taskId) {
        try {
            return client().getCompletion(
                    TaskIdRequest.newBuilder()
                            .setTaskId(taskId)
                            .build())
                    .getCompleted();

        } catch (StatusRuntimeException ex) {
            throw translate(ex);
        }
    }

    @Override
    public TaskStatistics getStatistics() {
        try {
            var response = client().getStatistics(
                    StatisticsRequest.newBuilder().build());

            return new TaskStatistics(
                    response.getTotal(),
                    response.getCompleted(),
                    response.getPending());

        } catch (StatusRuntimeException ex) {
            throw translate(ex);
        }
    }

    private RuntimeException translate(StatusRuntimeException ex) {
        if (ex.getStatus().getCode() == Status.Code.NOT_FOUND) {
            return new TaskLookupExceptions.NotFound(
                    "Requested task was not found");
        }

        return new TaskLookupExceptions.Unavailable(
                "Task Service unavailable via gRPC: "
                        + ex.getStatus().getCode());
    }

    @Override
    public void close() {
        channel.shutdownNow();
    }
}
