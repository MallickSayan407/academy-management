package com.subrata.studentmanagement.infra.cache;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class TieredCacheTest {

    record Dto(String name, int n) {}

    private TieredCache newCache() {
        return new TieredCache(new ObjectMapper(), new SimpleMeterRegistry(), null, 30, 1000, 0.1);
    }

    @Test
    void secondReadIsServedFromL1() {
        TieredCache cache = newCache();
        AtomicInteger loads = new AtomicInteger();
        Dto a = cache.get("d:1", Dto.class, Duration.ofSeconds(60), () -> { loads.incrementAndGet(); return new Dto("cs", 1); });
        Dto b = cache.get("d:1", Dto.class, Duration.ofSeconds(60), () -> { loads.incrementAndGet(); return new Dto("cs", 1); });
        assertThat(a).isEqualTo(b);
        assertThat(loads.get()).isEqualTo(1);
    }

    @Test
    void invalidateForcesReload() {
        TieredCache cache = newCache();
        AtomicInteger loads = new AtomicInteger();
        cache.get("k", Integer.class, Duration.ofSeconds(60), loads::incrementAndGet);
        cache.invalidate("k");
        Integer second = cache.get("k", Integer.class, Duration.ofSeconds(60), loads::incrementAndGet);
        assertThat(second).isEqualTo(2);
    }

    @Test
    void coldKeyStampedeCausesSingleLoad() throws Exception {
        TieredCache cache = newCache();
        AtomicInteger loads = new AtomicInteger();
        int n = 16;
        ExecutorService pool = Executors.newFixedThreadPool(n);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<String>> fs = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            fs.add(pool.submit(() -> {
                start.await();
                return cache.get("hot", String.class, Duration.ofSeconds(60), () -> {
                    loads.incrementAndGet();
                    try { Thread.sleep(200); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
                    return "x";
                });
            }));
        }
        start.countDown();
        for (Future<String> f : fs) {
            assertThat(f.get(5, TimeUnit.SECONDS)).isEqualTo("x");
        }
        pool.shutdown();
        assertThat(loads.get()).isEqualTo(1);
    }

    @Test
    void jitterStaysWithinBounds() {
        TieredCache cache = newCache();
        for (int i = 0; i < 200; i++) {
            long s = cache.jitteredSeconds(Duration.ofSeconds(100));
            assertThat(s).isBetween(90L, 110L);
        }
    }
}
