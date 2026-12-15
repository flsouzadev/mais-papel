package br.com.maispapel.api.service;

import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Rate limit em memória por chave (endpoint + IP), janela fixa.
 * Suficiente para uma instância; em múltiplas instâncias, trocar por Redis/Bucket4j.
 */
@Service
public class RateLimitService {

    private final Clock clock;
    private final ConcurrentHashMap<String, Window> windows = new ConcurrentHashMap<>();

    public RateLimitService(Clock clock) {
        this.clock = clock;
    }

    public boolean tryAcquire(String key, int limit, Duration duration) {
        if (limit <= 0) {
            return false;
        }

        Instant now = clock.instant();
        AtomicBoolean allowed = new AtomicBoolean(false);

        windows.compute(key, (k, current) -> {
            if (current == null || !now.isBefore(current.resetAt())) {
                Window fresh = new Window(now.plus(duration), new AtomicInteger(0));
                fresh.count().incrementAndGet();
                allowed.set(true);
                return fresh;
            }
            int count = current.count().incrementAndGet();
            allowed.set(count <= limit);
            return current;
        });

        if (windows.size() > 10_000) {
            Instant cleanupNow = clock.instant();
            windows.entrySet().removeIf(entry -> !cleanupNow.isBefore(entry.getValue().resetAt()));
        }

        return allowed.get();
    }

    private record Window(Instant resetAt, AtomicInteger count) {}
}
