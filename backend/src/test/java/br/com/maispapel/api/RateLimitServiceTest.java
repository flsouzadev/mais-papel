package br.com.maispapel.api;

import br.com.maispapel.api.service.RateLimitService;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RateLimitServiceTest {

    @Test
    void shouldAllowUpToLimitAndResetAfterWindow() {
        MutableClock clock = new MutableClock(Instant.parse("2026-01-01T00:00:00Z"));
        RateLimitService service = new RateLimitService(clock);
        Duration window = Duration.ofSeconds(60);

        assertTrue(service.tryAcquire("login:1.2.3.4", 2, window));
        assertTrue(service.tryAcquire("login:1.2.3.4", 2, window));
        assertFalse(service.tryAcquire("login:1.2.3.4", 2, window));

        clock.advance(Duration.ofSeconds(61));

        assertTrue(service.tryAcquire("login:1.2.3.4", 2, window));
    }

    @Test
    void shouldIsolateBucketsByKey() {
        MutableClock clock = new MutableClock(Instant.parse("2026-01-01T00:00:00Z"));
        RateLimitService service = new RateLimitService(clock);
        Duration window = Duration.ofSeconds(60);

        assertTrue(service.tryAcquire("login:1.1.1.1", 1, window));
        assertFalse(service.tryAcquire("login:1.1.1.1", 1, window));
        assertTrue(service.tryAcquire("login:2.2.2.2", 1, window));
    }

    private static final class MutableClock extends Clock {

        private Instant instant;

        MutableClock(Instant instant) {
            this.instant = instant;
        }

        void advance(Duration duration) {
            this.instant = this.instant.plus(duration);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return instant;
        }
    }
}
