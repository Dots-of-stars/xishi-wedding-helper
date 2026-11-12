package com.xishi.helper.security;

import com.xishi.helper.exception.BusinessException;
import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

@Service
public class RateLimitService {

    private static final int MAX_TRACKED_WINDOWS = 20_000;
    private final RateLimitProperties properties;
    private final ConcurrentHashMap<String, RateWindow> windows = new ConcurrentHashMap<>();

    public RateLimitService(RateLimitProperties properties) {
        this.properties = properties;
    }

    public void checkPublicAi(String clientIp) {
        String key = keyPart(clientIp);
        acquire("ai:public:minute:" + key, properties.getPublicAiPerMinute(), 60);
        acquire("ai:public:day:" + key, properties.getPublicAiPerDay(), 86_400);
    }

    public void checkMemberAi(Long memberId) {
        String key = memberId == null ? "unknown" : memberId.toString();
        acquire("ai:member:minute:" + key, properties.getMemberAiPerMinute(), 60);
        acquire("ai:member:day:" + key, properties.getMemberAiPerDay(), 86_400);
    }

    public void checkLogin(String clientIp, String username) {
        acquire("login:ip:" + keyPart(clientIp), properties.getLoginPerMinutePerIp(), 60);
        acquire(
                "login:account:" + keyPart(username).toLowerCase(Locale.ROOT),
                properties.getLoginPerFiveMinutesPerAccount(),
                300);
    }

    public void checkSmsCode(String clientIp, String phone) {
        acquire(
                "sms:phone:" + keyPart(phone),
                properties.getSmsPerPhone(),
                properties.getSmsPhoneWindowSeconds());
        acquire(
                "sms:ip:" + keyPart(clientIp),
                properties.getSmsPerIp(),
                properties.getSmsIpWindowSeconds());
    }

    public void checkSmsLogin(String clientIp, String phone) {
        acquire(
                "sms-login:ip:" + keyPart(clientIp),
                properties.getSmsLoginPerMinutePerIp(),
                60);
        acquire(
                "sms-login:phone:" + keyPart(phone),
                properties.getSmsLoginPerFiveMinutesPerPhone(),
                300);
    }

    private void acquire(String key, int limit, long windowSeconds) {
        if (limit <= 0) {
            return;
        }
        long now = System.nanoTime();
        long windowNanos = TimeUnit.SECONDS.toNanos(windowSeconds);
        RateWindow window = windows.computeIfAbsent(
                key,
                ignored -> new RateWindow(now, 0, now + windowNanos));

        synchronized (window) {
            if (now >= window.expiresAtNanos) {
                window.startedAtNanos = now;
                window.count = 0;
                window.expiresAtNanos = now + windowNanos;
            }
            if (window.count >= limit) {
                throw new BusinessException(429, "请求过于频繁，请稍后再试");
            }
            window.count++;
        }

        if (windows.size() > MAX_TRACKED_WINDOWS) {
            windows.entrySet().removeIf(entry -> now >= entry.getValue().expiresAtNanos);
        }
    }

    private String keyPart(String value) {
        if (value == null || value.isBlank()) {
            return "unknown";
        }
        String trimmed = value.trim();
        return trimmed.length() > 120 ? trimmed.substring(0, 120) : trimmed;
    }

    private static final class RateWindow {
        private long startedAtNanos;
        private int count;
        private long expiresAtNanos;

        private RateWindow(long startedAtNanos, int count, long expiresAtNanos) {
            this.startedAtNanos = startedAtNanos;
            this.count = count;
            this.expiresAtNanos = expiresAtNanos;
        }
    }
}
