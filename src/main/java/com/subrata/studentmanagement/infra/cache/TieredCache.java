package com.subrata.studentmanagement.infra.cache;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.time.Duration;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/**
 * Two-tier cache: L1 = in-process Caffeine, L2 = Redis (optional).
 * - Fail-open: any Redis problem falls back to the loader; Redis is skipped for a short cooldown.
 * - TTL jitter on L2 so keys written together do not all expire together.
 * - Single-flight on misses to prevent stampedes.
 * Values are stored as JSON. Never cache per-user data under a shared key.
 */
public class TieredCache {

    private static final Logger log = LoggerFactory.getLogger(TieredCache.class);
    private static final String PREFIX = "academy:";
    private static final long REDIS_COOLDOWN_NANOS = TimeUnit.SECONDS.toNanos(5);

    private final Cache<String, String> l1;
    private final StringRedisTemplate redis; // null => L2 disabled
    private final ObjectMapper mapper;
    private final MeterRegistry registry;
    private final double jitter;
    private final SingleFlight<String, String> flight = new SingleFlight<>();
    private volatile long redisDownUntilNanos = 0L;

    public TieredCache(ObjectMapper mapper, MeterRegistry registry, StringRedisTemplate redisOrNull,
                       long l1TtlSeconds, long l1MaxSize, double ttlJitter) {
        this.mapper = mapper;
        this.registry = registry;
        this.redis = redisOrNull;
        this.jitter = ttlJitter;
        this.l1 = Caffeine.newBuilder()
                .maximumSize(l1MaxSize)
                .expireAfterWrite(Duration.ofSeconds(l1TtlSeconds))
                .build();
    }

    public <T> T get(String key, Class<T> type, Duration ttl, Supplier<T> loader) {
        return load(key, mapper.constructType(type), ttl, loader);
    }

    public <T> T get(String key, TypeReference<T> type, Duration ttl, Supplier<T> loader) {
        return load(key, mapper.getTypeFactory().constructType(type), ttl, loader);
    }

    public void invalidate(String key) {
        l1.invalidate(key);
        if (redisUsable()) {
            try {
                redis.delete(PREFIX + key);
            } catch (RuntimeException e) {
                redisFailed(e);
            }
        }
    }

    public long coalescedCount() {
        return flight.coalescedCount();
    }

    private <T> T load(String key, JavaType type, Duration ttl, Supplier<T> loader) {
        String hit = l1.getIfPresent(key);
        if (hit != null) {
            count("l1", "hit");
            return read(hit, type);
        }
        String json = flight.execute(key, () -> {
            String again = l1.getIfPresent(key);
            if (again != null) {
                return again;
            }
            String fromRedis = redisGet(key);
            if (fromRedis != null) {
                count("l2", "hit");
                l1.put(key, fromRedis);
                return fromRedis;
            }
            count("all", "miss");
            T value = loader.get();
            if (value == null) {
                return null;
            }
            String serialized = write(value);
            l1.put(key, serialized);
            redisSet(key, serialized, ttl);
            return serialized;
        });
        return json == null ? null : read(json, type);
    }

    private boolean redisUsable() {
        if (redis == null) {
            return false;
        }
        long until = redisDownUntilNanos;
        return until == 0L || System.nanoTime() - until >= 0;
    }

    private void redisFailed(RuntimeException e) {
        redisDownUntilNanos = System.nanoTime() + REDIS_COOLDOWN_NANOS;
        count("l2", "error");
        log.warn("Redis unavailable, failing open for 5s: {}", e.toString());
    }

    private String redisGet(String key) {
        if (!redisUsable()) {
            return null;
        }
        try {
            return redis.opsForValue().get(PREFIX + key);
        } catch (RuntimeException e) {
            redisFailed(e);
            return null;
        }
    }

    private void redisSet(String key, String value, Duration ttl) {
        if (!redisUsable()) {
            return;
        }
        try {
            redis.opsForValue().set(PREFIX + key, value, Duration.ofSeconds(jitteredSeconds(ttl)));
        } catch (RuntimeException e) {
            redisFailed(e);
        }
    }

    long jitteredSeconds(Duration ttl) {
        double factor = 1.0 + ThreadLocalRandom.current().nextDouble(-jitter, jitter);
        return Math.max(1L, (long) (ttl.getSeconds() * factor));
    }

    private void count(String tier, String result) {
        registry.counter("academy.cache", "tier", tier, "result", result).increment();
    }

    private String write(Object value) {
        try {
            return mapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Cache serialization failed", e);
        }
    }

    private <T> T read(String json, JavaType type) {
        try {
            return mapper.readValue(json, type);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Cache deserialization failed", e);
        }
    }
}
