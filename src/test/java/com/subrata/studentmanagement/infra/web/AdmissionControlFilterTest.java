package com.subrata.studentmanagement.infra.web;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.assertThat;

class AdmissionControlFilterTest {

    @Test
    void shedsWith503AndRetryAfterWhenSaturated() throws Exception {
        SimpleMeterRegistry reg = new SimpleMeterRegistry();
        LoadMonitor lm = new LoadMonitor(1, 0.8, reg);
        AdmissionControlFilter filter = new AdmissionControlFilter(lm, reg, 1, 0, 100, 2);

        CountDownLatch entered = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        FilterChain blocking = (rq, rs) -> {
            entered.countDown();
            try { release.await(5, TimeUnit.SECONDS); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        };

        ExecutorService ex = Executors.newSingleThreadExecutor();
        Future<?> first = ex.submit(() -> {
            filter.doFilter(new MockHttpServletRequest("GET", "/api/x"), new MockHttpServletResponse(), blocking);
            return null;
        });
        assertThat(entered.await(2, TimeUnit.SECONDS)).isTrue();

        MockHttpServletResponse second = new MockHttpServletResponse();
        filter.doFilter(new MockHttpServletRequest("GET", "/api/y"), second, (rq, rs) -> {
            throw new AssertionError("must not be admitted");
        });
        assertThat(second.getStatus()).isEqualTo(503);
        assertThat(second.getHeader("Retry-After")).isEqualTo("2");

        release.countDown();
        first.get(2, TimeUnit.SECONDS);
        ex.shutdown();

        // capacity is free again
        MockHttpServletResponse third = new MockHttpServletResponse();
        filter.doFilter(new MockHttpServletRequest("GET", "/api/z"), third, (rq, rs) -> { });
        assertThat(third.getStatus()).isEqualTo(200);
    }
}
