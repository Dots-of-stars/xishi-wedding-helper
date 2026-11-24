package com.xishi.helper.security;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

@Component
@ConditionalOnProperty(
        name = "app.rate-limit.store",
        havingValue = "memory",
        matchIfMissing = true)
public class InMemoryRateLimitStore implements RateLimitStore {

    private static final int MAX_TRACKED_WINDOWS = 20_000;
    private final ConcurrentHashMap<String, RateWindow> windows = new ConcurrentHashMap<>();

    @Override
    public boolean tryAcquire(String key, int limit, long windowSeconds) {
        if (limit <= 0) {
            return true;
        }
        long now = System.nanoTime();
        long windowNanos = TimeUnit.SECONDS.toNanos(windowSeconds);
        RateWindow window = windows.computeIfAbsent(
                key,
                ignored -> new RateWindow(0, now + windowNanos));

        synchronized (window) {
            if (now >= window.expiresAtNanos) {
                window.count = 0;
                window.expiresAtNanos = now + windowNanos;
            }
            if (window.count >= limit) {
                return false;
            }
            window.count++;
        }

        if (windows.size() > MAX_TRACKED_WINDOWS) {
            windows.entrySet().removeIf(entry -> now >= entry.getValue().expiresAtNanos);
        }
        return true;
    }

    private static final class RateWindow {
        private int count;
        private long expiresAtNanos;

        private RateWindow(int count, long expiresAtNanos) {
            this.count = count;
            this.expiresAtNanos = expiresAtNanos;
        }
    }
}
