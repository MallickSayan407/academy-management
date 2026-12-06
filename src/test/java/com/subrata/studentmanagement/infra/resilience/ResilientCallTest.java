package com.subrata.studentmanagement.infra.resilience;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ResilientCallTest {

    @Test
    void retriesTransientFailures() {
        ResilientCall rc = new ResilientCall(new SimpleMeterRegistry(),
                new ResilientCall.Settings(3, 1, 20, 10, 50f, 1000, 8, 50));
        AtomicInteger calls = new AtomicInteger();
        String out = rc.call("t1", () -> {
            if (calls.incrementAndGet() < 3) throw new IllegalStateException("transient");
            return "ok";
        });
        assertThat(out).isEqualTo("ok");
        assertThat(calls.get()).isEqualTo(3);
    }

    @Test
    void circuitOpensAndStopsCallingDownstream() {
        ResilientCall rc = new ResilientCall(new SimpleMeterRegistry(),
                new ResilientCall.Settings(1, 1, 3, 3, 50f, 60_000, 8, 50));
        AtomicInteger calls = new AtomicInteger();
        for (int i = 0; i < 3; i++) {
            assertThatThrownBy(() -> rc.call("t2", () -> { calls.incrementAndGet(); throw new IllegalStateException("down"); }))
                    .isInstanceOf(IllegalStateException.class);
        }
        assertThatThrownBy(() -> rc.call("t2", () -> { calls.incrementAndGet(); return "x"; }))
                .isInstanceOf(CallNotPermittedException.class);
        assertThat(calls.get()).isEqualTo(3);
    }

    @Test
    void fallbackIsUsedWhenPrimaryFails() {
        ResilientCall rc = new ResilientCall(new SimpleMeterRegistry(),
                new ResilientCall.Settings(1, 1, 20, 10, 50f, 1000, 8, 50));
        String out = rc.callWithFallback("t3",
                () -> { throw new IllegalStateException("strong model down"); },
                () -> "fast-model-answer");
        assertThat(out).isEqualTo("fast-model-answer");
    }
}
