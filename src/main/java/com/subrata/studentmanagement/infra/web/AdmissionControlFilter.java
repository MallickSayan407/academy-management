package com.subrata.studentmanagement.infra.web;

import io.micrometer.core.instrument.MeterRegistry;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

/**
 * Bounded admission: at most N requests execute, at most Q wait (for at most W ms);
 * everything else is shed immediately with 503 + Retry-After instead of piling up.
 */
public class AdmissionControlFilter extends OncePerRequestFilter {

    private final Semaphore permits;
    private final LoadMonitor load;
    private final MeterRegistry registry;
    private final int maxQueue;
    private final long maxWaitMs;
    private final int retryAfterSeconds;

    public AdmissionControlFilter(LoadMonitor load, MeterRegistry registry,
                                  @Value("${academy.admission.max-concurrent:64}") int maxConcurrent,
                                  @Value("${academy.admission.max-queue:128}") int maxQueue,
                                  @Value("${academy.admission.max-wait-ms:2000}") long maxWaitMs,
                                  @Value("${academy.admission.retry-after-seconds:2}") int retryAfterSeconds) {
        this.load = load;
        this.registry = registry;
        this.permits = new Semaphore(maxConcurrent);
        this.maxQueue = maxQueue;
        this.maxWaitMs = maxWaitMs;
        this.retryAfterSeconds = retryAfterSeconds;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return request.getRequestURI().startsWith("/actuator");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        if (!permits.tryAcquire()) {
            if (!load.tryEnterQueue(maxQueue)) {
                shed(res, "queue_full");
                return;
            }
            boolean acquired;
            try {
                acquired = permits.tryAcquire(maxWaitMs, TimeUnit.MILLISECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                shed(res, "interrupted");
                return;
            } finally {
                load.leaveQueue();
            }
            if (!acquired) {
                shed(res, "wait_timeout");
                return;
            }
        }
        load.enter();
        try {
            if (load.isBrownout()) {
                res.setHeader("X-Brownout", "1");
            }
            chain.doFilter(req, res);
        } finally {
            load.exit();
            permits.release();
        }
    }

    private void shed(HttpServletResponse res, String reason) throws IOException {
        registry.counter("academy.shed", "reason", reason).increment();
        res.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
        res.setHeader("Retry-After", String.valueOf(retryAfterSeconds));
        res.setContentType("application/json");
        res.getWriter().write("{\"error\":\"overloaded\",\"reason\":\"" + reason + "\"}");
    }
}
