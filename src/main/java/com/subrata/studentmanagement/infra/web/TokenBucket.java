package com.subrata.studentmanagement.infra.web;

import java.util.function.LongSupplier;

public final class TokenBucket {
    private final double capacity;
    private final double refillPerSec;
    private final LongSupplier nanoClock;
    private double tokens;
    private long last;

    public TokenBucket(double capacity, double refillPerSec, LongSupplier nanoClock) {
        this.capacity = capacity;
        this.refillPerSec = refillPerSec;
        this.nanoClock = nanoClock;
        this.tokens = capacity;
        this.last = nanoClock.getAsLong();
    }

    public synchronized boolean tryConsume() {
        refill();
        if (tokens >= 1.0) {
            tokens -= 1.0;
            return true;
        }
        return false;
    }

    public synchronized long retryAfterSeconds() {
        refill();
        if (refillPerSec <= 0) {
            return 60;
        }
        return Math.max(1L, (long) Math.ceil((1.0 - tokens) / refillPerSec));
    }

    private void refill() {
        long now = nanoClock.getAsLong();
        double elapsedSec = (now - last) / 1_000_000_000.0;
        tokens = Math.min(capacity, tokens + elapsedSec * refillPerSec);
        last = now;
    }
}
