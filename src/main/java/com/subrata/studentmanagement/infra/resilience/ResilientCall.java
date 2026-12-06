package com.subrata.studentmanagement.infra.resilience;

import io.github.resilience4j.bulkhead.Bulkhead;
import io.github.resilience4j.bulkhead.BulkheadConfig;
import io.github.resilience4j.bulkhead.BulkheadFullException;
import io.github.resilience4j.bulkhead.BulkheadRegistry;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.core.IntervalFunction;
import io.github.resilience4j.micrometer.tagged.TaggedBulkheadMetrics;
import io.github.resilience4j.micrometer.tagged.TaggedCircuitBreakerMetrics;
import io.github.resilience4j.micrometer.tagged.TaggedRetryMetrics;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import io.github.resilience4j.retry.RetryRegistry;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.function.Supplier;

/**
 * Wraps a downstream call (e.g. the face service) with:
 * Retry(jittered exponential backoff) -> CircuitBreaker -> Bulkhead -> your supplier.
 * Set HTTP connect/read TIMEOUTS on the underlying client as well (see docs/INTEGRATION.md).
 */
public class ResilientCall {

    private static final Logger log = LoggerFactory.getLogger(ResilientCall.class);

    public record Settings(int maxAttempts, long baseBackoffMs,
                           int cbWindow, int cbMinCalls, float cbFailureRatePercent, long cbOpenMs,
                           int bulkheadMax, long bulkheadWaitMs) {
        public static Settings defaults() {
            return new Settings(3, 150, 20, 10, 50f, 10_000, 16, 200);
        }
    }

    private final CircuitBreakerRegistry cbRegistry;
    private final BulkheadRegistry bhRegistry;
    private final RetryRegistry retryRegistry;
    private final MeterRegistry meters;

    public ResilientCall(MeterRegistry meters, Settings s) {
        this.meters = meters;
        this.cbRegistry = CircuitBreakerRegistry.of(CircuitBreakerConfig.custom()
                .slidingWindowType(CircuitBreakerConfig.SlidingWindowType.COUNT_BASED)
                .slidingWindowSize(s.cbWindow())
                .minimumNumberOfCalls(s.cbMinCalls())
                .failureRateThreshold(s.cbFailureRatePercent())
                .waitDurationInOpenState(Duration.ofMillis(s.cbOpenMs()))
                .build());
        this.bhRegistry = BulkheadRegistry.of(BulkheadConfig.custom()
                .maxConcurrentCalls(s.bulkheadMax())
                .maxWaitDuration(Duration.ofMillis(s.bulkheadWaitMs()))
                .build());
        this.retryRegistry = RetryRegistry.of(RetryConfig.custom()
                .maxAttempts(s.maxAttempts())
                .intervalFunction(IntervalFunction.ofExponentialRandomBackoff(s.baseBackoffMs(), 2.0, 0.5))
                .retryOnException(ex -> !(ex instanceof CallNotPermittedException
                        || ex instanceof BulkheadFullException
                        || ex instanceof IllegalArgumentException))
                .build());
        TaggedCircuitBreakerMetrics.ofCircuitBreakerRegistry(cbRegistry).bindTo(meters);
        TaggedBulkheadMetrics.ofBulkheadRegistry(bhRegistry).bindTo(meters);
        TaggedRetryMetrics.ofRetryRegistry(retryRegistry).bindTo(meters);
    }

    public <T> T call(String name, Supplier<T> supplier) {
        Supplier<T> decorated = Bulkhead.decorateSupplier(bhRegistry.bulkhead(name), supplier);
        decorated = CircuitBreaker.decorateSupplier(cbRegistry.circuitBreaker(name), decorated);
        decorated = Retry.decorateSupplier(retryRegistry.retry(name), decorated);
        return decorated.get();
    }

    /** Primary (e.g. strong model / main service) then fallback (e.g. fast model / degraded path). */
    public <T> T callWithFallback(String name, Supplier<T> primary, Supplier<T> fallback) {
        try {
            return call(name, primary);
        } catch (RuntimeException e) {
            log.warn("{} failed ({}), using fallback", name, e.toString());
            meters.counter("academy.fallback", "name", name).increment();
            return fallback.get();
        }
    }
}
