package com.subrata.studentmanagement.infra.cache;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SingleFlightTest {

    @Test
    void concurrentCallersShareOneLoad() throws Exception {
        SingleFlight<String, String> sf = new SingleFlight<>();
        AtomicInteger loads = new AtomicInteger();
        int n = 20;
        ExecutorService pool = Executors.newFixedThreadPool(n);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<String>> results = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            results.add(pool.submit(() -> {
                start.await();
                return sf.execute("k", () -> {
                    loads.incrementAndGet();
                    sleep(300);
                    return "v";
                });
            }));
        }
        start.countDown();
        for (Future<String> f : results) {
            assertThat(f.get(5, TimeUnit.SECONDS)).isEqualTo("v");
        }
        pool.shutdown();
        assertThat(loads.get()).isEqualTo(1);
        assertThat(sf.coalescedCount()).isEqualTo(n - 1);
    }

    @Test
    void failureIsPropagatedAndKeyIsReleased() {
        SingleFlight<String, String> sf = new SingleFlight<>();
        assertThatThrownBy(() -> sf.execute("k", () -> { throw new IllegalStateException("boom"); }))
                .isInstanceOf(IllegalStateException.class);
        assertThat(sf.execute("k", () -> "ok")).isEqualTo("ok");
    }

    private static void sleep(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }
}
