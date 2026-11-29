package com.example.messaging;

import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class TaskEventConsumer {
    private final TaskEventProcessor processor;

    @RabbitListener(queues = TaskMessagingConfig.QUEUE)
    public void receive(String json) {
        processor.process(json);
    }
}
