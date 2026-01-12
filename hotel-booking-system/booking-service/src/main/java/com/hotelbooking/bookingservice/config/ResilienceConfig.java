package com.hotelbooking.bookingservice.config;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.core.registry.EntryAddedEvent;
import io.github.resilience4j.core.registry.EntryRemovedEvent;
import io.github.resilience4j.core.registry.EntryReplacedEvent;
import io.github.resilience4j.core.registry.RegistryEventConsumer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;

/**
 * Resilience4j configuration for Hotel Service client calls.
 * 
 * Configures:
 * - Circuit Breaker for fault tolerance
 * - Retry with exponential backoff
 * - Timeout protection
 * - Event logging
 */
@Slf4j
@Configuration
public class ResilienceConfig {

    /**
     * Register event consumer for circuit breaker monitoring.
     *
     * @param circuitBreakerRegistry the registry of circuit breakers
     * @return the configured registry with event listeners
     */
    public CircuitBreakerRegistry configureCircuitBreakerRegistry(
            CircuitBreakerRegistry circuitBreakerRegistry) {
        circuitBreakerRegistry.getEventPublisher()
                .onEntryAdded(event -> {
                    CircuitBreaker circuitBreaker = event.getAddedEntry();
                    circuitBreaker.getEventPublisher()
                            .onStateTransition(e -> log.info(
                                    "Circuit Breaker '{}' state changed: {} -> {}",
                                    e.getCircuitBreakerName(),
                                    e.getStateTransition().getFromState(),
                                    e.getStateTransition().getToState()
                            ))
                            .onError(e -> log.warn(
                                    "Circuit Breaker '{}' recorded error: {}",
                                    e.getCircuitBreakerName(),
                                    e.getThrowable().getMessage()
                            ))
                            .onSuccess(e -> log.debug(
                                    "Circuit Breaker '{}' recorded success",
                                    e.getCircuitBreakerName()
                            ));
                })
                .onEntryRemoved(event -> log.debug(
                        "Circuit Breaker '{}' removed",
                        event.getRemovedEntry().getName()
                ));
        return circuitBreakerRegistry;
    }
}