package com.example.interservice;

import com.example.contracts.grpc.CompletionReply;
import com.example.contracts.grpc.StatisticsReply;
import com.example.contracts.grpc.StatisticsRequest;
import com.example.contracts.grpc.TaskIdRequest;
import com.example.contracts.grpc.TaskLookupGrpc;
import com.example.contracts.grpc.TaskReply;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.function.Supplier;

@Component
@RequiredArgsConstructor
public class TaskLookupGrpcService
        extends TaskLookupGrpc.TaskLookupImplBase {

    private final TaskLookupService taskLookupService;

    @Override
    public void getTask(
            TaskIdRequest request,
            StreamObserver<TaskReply> observer) {

        respond(observer, () -> {
            var task = taskLookupService.getTask(request.getTaskId());

            return TaskReply.newBuilder()
                    .setId(task.id())
                    .setTitle(task.title())
                    .setCompleted(task.completed())
                    .build();
        });
    }

    @Override
    public void getCompletion(
            TaskIdRequest request,
            StreamObserver<CompletionReply> observer) {

        respond(observer, () -> CompletionReply.newBuilder()
                .setCompleted(
                        taskLookupService.isCompleted(request.getTaskId())
                )
                .build());
    }

    @Override
    public void getStatistics(
            StatisticsRequest request,
            StreamObserver<StatisticsReply> observer) {

        respond(observer, () -> {
            var stats = taskLookupService.getStatistics();

            return StatisticsReply.newBuilder()
                    .setTotal(stats.total())
                    .setCompleted(stats.completed())
                    .setPending(stats.pending())
                    .build();
        });
    }

    private <T> void respond(
            StreamObserver<T> observer,
            Supplier<T> operation) {

        try {
            T response = operation.get();
            observer.onNext(response);
            observer.onCompleted();

        } catch (TaskLookupNotFoundException ex) {
            observer.onError(
                    Status.NOT_FOUND
                            .withDescription(ex.getMessage())
                            .asRuntimeException()
            );

        } catch (RuntimeException ex) {
            observer.onError(
                    Status.INTERNAL
                            .withDescription("Task lookup failed")
                            .withCause(ex)
                            .asRuntimeException()
            );
        }
    }
}
