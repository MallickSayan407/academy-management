package com.subrata.studentmanagement.infra.web;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;

/** Per-IP token bucket. Stricter bucket for sensitive paths (login, face, password). */
public class RateLimitFilter extends OncePerRequestFilter {

    private final Cache<String, TokenBucket> buckets = Caffeine.newBuilder()
            .maximumSize(100_000).expireAfterAccess(Duration.ofMinutes(10)).build();
    private final MeterRegistry registry;
    private final boolean enabled;
    private final boolean trustForwardedFor;
    private final double capacity, refill, strictCapacity, strictRefill;
    private final List<String> strictPaths;

    public RateLimitFilter(MeterRegistry registry,
                           @Value("${academy.ratelimit.enabled:true}") boolean enabled,
                           @Value("${academy.ratelimit.trust-forwarded-for:true}") boolean trustForwardedFor,
                           @Value("${academy.ratelimit.capacity:120}") double capacity,
                           @Value("${academy.ratelimit.refill-per-sec:60}") double refill,
                           @Value("${academy.ratelimit.strict-capacity:10}") double strictCapacity,
                           @Value("${academy.ratelimit.strict-refill-per-sec:0.5}") double strictRefill,
                           @Value("${academy.ratelimit.strict-paths:login,/face/,password}") String strictPaths) {
        this.registry = registry;
        this.enabled = enabled;
        this.trustForwardedFor = trustForwardedFor;
        this.capacity = capacity;
        this.refill = refill;
        this.strictCapacity = strictCapacity;
        this.strictRefill = strictRefill;
        this.strictPaths = Arrays.stream(strictPaths.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !enabled || request.getRequestURI().startsWith("/actuator");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        String path = req.getRequestURI();
        boolean strict = strictPaths.stream().anyMatch(path::contains);
        String key = clientIp(req) + (strict ? "|strict" : "|general");
        TokenBucket bucket = buckets.get(key, k -> strict
                ? new TokenBucket(strictCapacity, strictRefill, System::nanoTime)
                : new TokenBucket(capacity, refill, System::nanoTime));
        if (bucket.tryConsume()) {
            chain.doFilter(req, res);
            return;
        }
        registry.counter("academy.ratelimited", "strict", String.valueOf(strict)).increment();
        res.setStatus(429);
        res.setHeader("Retry-After", String.valueOf(bucket.retryAfterSeconds()));
        res.setContentType("application/json");
        res.getWriter().write("{\"error\":\"rate_limited\"}");
    }

    private String clientIp(HttpServletRequest req) {
        if (trustForwardedFor) {
            String xff = req.getHeader("X-Forwarded-For");
            if (xff != null && !xff.isBlank()) {
                return xff.split(",")[0].trim();
            }
        }
        return req.getRemoteAddr();
    }
}
