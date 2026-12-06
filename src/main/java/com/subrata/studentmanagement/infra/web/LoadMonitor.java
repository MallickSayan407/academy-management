package com.subrata.studentmanagement.infra.web;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Tracks in-flight and queued requests. Services can ask isBrownout() and skip
 * OPTIONAL work (dashboard aggregates, enrichment, etc.) while under load.
 */
public class LoadMonitor {

    private final AtomicInteger inFlight = new AtomicInteger();
    private final AtomicInteger waiting = new AtomicInteger();
    private final int capacity;
    private final double brownoutRatio;

    public LoadMonitor(int capacity, double brownoutRatio, MeterRegistry registry) {
        this.capacity = capacity;
        this.brownoutRatio = brownoutRatio;
        Gauge.builder("academy.admission.inflight", inFlight, AtomicInteger::get).register(registry);
        Gauge.builder("academy.admission.queued", waiting, AtomicInteger::get).register(registry);
        Gauge.builder("academy.brownout", this, m -> m.isBrownout() ? 1.0 : 0.0).register(registry);
    }

    void enter() { inFlight.incrementAndGet(); }

    void exit() { inFlight.decrementAndGet(); }

    boolean tryEnterQueue(int maxQueue) {
        if (waiting.incrementAndGet() > maxQueue) {
            waiting.decrementAndGet();
            return false;
        }
        return true;
    }

    void leaveQueue() { waiting.decrementAndGet(); }

    public int inFlight() { return inFlight.get(); }

    public boolean isBrownout() {
        return inFlight.get() >= capacity * brownoutRatio || waiting.get() > 0;
    }
}
