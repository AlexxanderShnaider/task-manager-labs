package com.example.interservice;

import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.retry.RetryRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class ResilienceEventLogger {

    private static final Logger log =
            LoggerFactory.getLogger(ResilienceEventLogger.class);

    private final CircuitBreakerRegistry circuitBreakers;
    private final RetryRegistry retries;

    public ResilienceEventLogger(
            CircuitBreakerRegistry circuitBreakers,
            RetryRegistry retries) {

        this.circuitBreakers = circuitBreakers;
        this.retries = retries;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void registerListeners() {

        retries.retry("taskLookup")
                .getEventPublisher()
                .onRetry(event ->
                        log.warn(
                                "RETRY attempt={} reason={}",
                                event.getNumberOfRetryAttempts(),
                                event.getLastThrowable().toString()));

        circuitBreakers.circuitBreaker("taskLookup")
                .getEventPublisher()
                .onStateTransition(event ->
                        log.warn(
                                "CIRCUIT BREAKER transition={}",
                                event.getStateTransition()));
    }
}
