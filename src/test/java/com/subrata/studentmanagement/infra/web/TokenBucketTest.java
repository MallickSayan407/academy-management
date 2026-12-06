package com.subrata.studentmanagement.infra.web;

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;

class TokenBucketTest {

    @Test
    void allowsBurstThenRejectsThenRefills() {
        AtomicLong now = new AtomicLong(0);
        TokenBucket b = new TokenBucket(3, 1.0, now::get);
        assertThat(b.tryConsume()).isTrue();
        assertThat(b.tryConsume()).isTrue();
        assertThat(b.tryConsume()).isTrue();
        assertThat(b.tryConsume()).isFalse();
        assertThat(b.retryAfterSeconds()).isGreaterThanOrEqualTo(1);
        now.addAndGet(2_000_000_000L); // 2 seconds -> 2 tokens
        assertThat(b.tryConsume()).isTrue();
        assertThat(b.tryConsume()).isTrue();
        assertThat(b.tryConsume()).isFalse();
    }
}
