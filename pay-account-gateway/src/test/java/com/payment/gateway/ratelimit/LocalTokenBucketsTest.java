package com.payment.gateway.ratelimit;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;

class LocalTokenBucketsTest {

    @Test
    void rejectsAfterConservativeBurstAndRefillsOverTime() {
        MutableClock clock = new MutableClock();
        CompositeRateLimiter.LocalTokenBuckets buckets =
                new CompositeRateLimiter.LocalTokenBuckets(2, 2, 60_000, clock);

        assertThat(buckets.tryAcquire("caller")).isTrue();
        assertThat(buckets.tryAcquire("caller")).isTrue();
        assertThat(buckets.tryAcquire("caller")).isFalse();

        clock.advanceMillis(500);
        assertThat(buckets.tryAcquire("caller")).isTrue();
        assertThat(buckets.tryAcquire("caller")).isFalse();
    }

    private static final class MutableClock extends Clock {
        private long millis;

        void advanceMillis(long amount) {
            millis += amount;
        }

        @Override
        public ZoneId getZone() {
            return ZoneId.of("UTC");
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return Instant.ofEpochMilli(millis);
        }

        @Override
        public long millis() {
            return millis;
        }
    }
}
