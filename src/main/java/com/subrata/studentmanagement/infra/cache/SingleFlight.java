package com.subrata.studentmanagement.infra.cache;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;

/**
 * Request coalescing: concurrent callers asking for the same key share ONE load.
 * Prevents cache stampedes (thundering herd) on cold or expired keys.
 * NOTE: the loader must have its own timeouts, followers wait for the leader.
 */
public final class SingleFlight<K, V> {

    private final ConcurrentHashMap<K, CompletableFuture<V>> inflight = new ConcurrentHashMap<>();
    private final AtomicLong coalesced = new AtomicLong();

    public V execute(K key, Supplier<V> loader) {
        CompletableFuture<V> mine = new CompletableFuture<>();
        CompletableFuture<V> existing = inflight.putIfAbsent(key, mine);
        if (existing != null) {
            coalesced.incrementAndGet();
            try {
                return existing.join();
            } catch (CompletionException e) {
                if (e.getCause() instanceof RuntimeException re) {
                    throw re;
                }
                throw e;
            }
        }
        try {
            V value = loader.get();
            mine.complete(value);
            return value;
        } catch (RuntimeException | Error t) {
            mine.completeExceptionally(t);
            throw t;
        } finally {
            inflight.remove(key, mine);
        }
    }

    /** Number of callers that piggy-backed on another caller's load. */
    public long coalescedCount() {
        return coalesced.get();
    }
}
