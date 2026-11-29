package com.example.messaging;

import org.springframework.amqp.core.*;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
public class TaskMessagingConfig {
    public static final String EXCHANGE = "task.events.exchange";
    public static final String QUEUE = "task.events.queue";
    public static final String DLX = "task.events.dlx";
    public static final String DLQ = "task.events.dead.queue";

    @Bean
    TopicExchange taskExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    @Bean
    DirectExchange deadExchange() {
        return new DirectExchange(DLX, true, false);
    }

    @Bean
    Queue taskQueue() {
        return QueueBuilder.durable(QUEUE)
                .deadLetterExchange(DLX)
                .deadLetterRoutingKey("tasks.dead")
                .build();
    }

    @Bean
    Queue deadQueue() {
        return QueueBuilder.durable(DLQ).build();
    }

    @Bean
    Binding taskBinding(@Qualifier("taskQueue") Queue queue,
                        TopicExchange taskExchange) {
        return BindingBuilder.bind(queue)
                .to(taskExchange).with("tasks.#");
    }

    @Bean
    Binding deadBinding(@Qualifier("deadQueue") Queue queue,
                        DirectExchange deadExchange) {
        return BindingBuilder.bind(queue)
                .to(deadExchange).with("tasks.dead");
    }
}
