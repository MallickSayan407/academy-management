package com.subrata.studentmanagement.infra.bench;

import com.subrata.studentmanagement.infra.cache.TieredCache;
import com.subrata.studentmanagement.infra.web.LoadMonitor;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;

/**
 * Benchmark-only endpoints (profile "bench"). They simulate a slow upstream (default 850 ms)
 * so caching, single-flight, admission control and brownout can be measured reproducibly.
 */
@RestController
@Profile("bench")
@RequestMapping("/bench")
public class BenchController {

    private final TieredCache cache;
    private final LoadMonitor load;
    private final Counter upstreamCalls;
    private final long upstreamMs;

    public BenchController(TieredCache cache, LoadMonitor load, MeterRegistry registry,
                           @Value("${academy.bench.upstream-ms:850}") long upstreamMs) {
        this.cache = cache;
        this.load = load;
        this.upstreamCalls = registry.counter("academy.bench.upstream.calls");
        this.upstreamMs = upstreamMs;
    }

    /** Baseline: every request hits the slow upstream. */
    @GetMapping("/slow")
    public String slow(@RequestParam(defaultValue = "0") String k) {
        return upstream(k, upstreamMs);
    }

    /** Same work, but through the two-tier cache + single-flight. */
    @GetMapping("/cached")
    public String cached(@RequestParam(defaultValue = "0") String k) {
        return cache.get("bench:" + k, String.class, Duration.ofSeconds(60), () -> upstream(k, upstreamMs));
    }

    /** Cached core + an OPTIONAL extra call that brownout mode drops under load. */
    @GetMapping("/full")
    public String full(@RequestParam(defaultValue = "0") String k) {
        String core = cached(k);
        if (load.isBrownout()) {
            return core + "|optional=skipped";
        }
        return core + "|" + upstream("opt-" + k, upstreamMs / 2);
    }

    private String upstream(String k, long ms) {
        upstreamCalls.increment();
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return "result-" + k;
    }
}
