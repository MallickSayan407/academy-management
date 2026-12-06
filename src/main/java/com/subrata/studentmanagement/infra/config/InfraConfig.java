package com.subrata.studentmanagement.infra.config;

import com.subrata.studentmanagement.infra.cache.TieredCache;
import com.subrata.studentmanagement.infra.resilience.ResilientCall;
import com.subrata.studentmanagement.infra.web.AdmissionControlFilter;
import com.subrata.studentmanagement.infra.web.LoadMonitor;
import com.subrata.studentmanagement.infra.web.RateLimitFilter;
import com.subrata.studentmanagement.infra.web.RequestIdFilter;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.core.Ordered;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.StringRedisTemplate;

@Configuration
public class InfraConfig {

    @Bean
    LoadMonitor loadMonitor(MeterRegistry registry,
                            @Value("${academy.admission.max-concurrent:64}") int maxConcurrent,
                            @Value("${academy.admission.brownout-ratio:0.8}") double ratio) {
        return new LoadMonitor(maxConcurrent, ratio, registry);
    }

    @Bean
    TieredCache tieredCache(ObjectMapper mapper, MeterRegistry registry,
                            ObjectProvider<StringRedisTemplate> redis,
                            @Value("${academy.cache.redis.enabled:false}") boolean redisEnabled,
                            @Value("${academy.cache.l1.ttl-seconds:30}") long l1Ttl,
                            @Value("${academy.cache.l1.max-size:10000}") long l1Max,
                            @Value("${academy.cache.ttl-jitter:0.1}") double jitter) {
        return new TieredCache(mapper, registry, redisEnabled ? redis.getIfAvailable() : null, l1Ttl, l1Max, jitter);
    }

    @Bean
    ResilientCall resilientCall(MeterRegistry registry) {
        return new ResilientCall(registry, ResilientCall.Settings.defaults());
    }

    // Filters are registered here (not as @Component) so @WebMvcTest slices do not try to load them.
    @Bean
    FilterRegistrationBean<RequestIdFilter> requestIdFilterRegistration() {
        FilterRegistrationBean<RequestIdFilter> r = new FilterRegistrationBean<>(new RequestIdFilter());
        r.setOrder(Ordered.HIGHEST_PRECEDENCE);
        return r;
    }

    @Bean
    FilterRegistrationBean<RateLimitFilter> rateLimitFilterRegistration(MeterRegistry registry,
            @Value("${academy.ratelimit.enabled:true}") boolean enabled,
            @Value("${academy.ratelimit.trust-forwarded-for:true}") boolean trustXff,
            @Value("${academy.ratelimit.capacity:120}") double capacity,
            @Value("${academy.ratelimit.refill-per-sec:60}") double refill,
            @Value("${academy.ratelimit.strict-capacity:10}") double strictCapacity,
            @Value("${academy.ratelimit.strict-refill-per-sec:0.5}") double strictRefill,
            @Value("${academy.ratelimit.strict-paths:login,/face/,password}") String strictPaths) {
        FilterRegistrationBean<RateLimitFilter> r = new FilterRegistrationBean<>(
                new RateLimitFilter(registry, enabled, trustXff, capacity, refill, strictCapacity, strictRefill, strictPaths));
        r.setOrder(Ordered.HIGHEST_PRECEDENCE + 5);
        return r;
    }

    @Bean
    FilterRegistrationBean<AdmissionControlFilter> admissionFilterRegistration(LoadMonitor load, MeterRegistry registry,
            @Value("${academy.admission.max-concurrent:64}") int maxConcurrent,
            @Value("${academy.admission.max-queue:128}") int maxQueue,
            @Value("${academy.admission.max-wait-ms:2000}") long maxWaitMs,
            @Value("${academy.admission.retry-after-seconds:2}") int retryAfter) {
        FilterRegistrationBean<AdmissionControlFilter> r = new FilterRegistrationBean<>(
                new AdmissionControlFilter(load, registry, maxConcurrent, maxQueue, maxWaitMs, retryAfter));
        r.setOrder(Ordered.HIGHEST_PRECEDENCE + 10);
        return r;
    }
}
