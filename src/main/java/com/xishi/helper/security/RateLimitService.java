package com.xishi.helper.security;

import com.xishi.helper.exception.BusinessException;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
public class RateLimitService {

    private final RateLimitProperties properties;
    private final RateLimitStore store;

    public RateLimitService(RateLimitProperties properties, RateLimitStore store) {
        this.properties = properties;
        this.store = store;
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

    public void checkFeedback(Long memberId) {
        String key = memberId == null ? "unknown" : memberId.toString();
        acquire("feedback:minute:" + key, properties.getFeedbackPerMinute(), 60);
        acquire("feedback:day:" + key, properties.getFeedbackPerDay(), 86_400);
    }

    private void acquire(String key, int limit, long windowSeconds) {
        if (!store.tryAcquire(key, limit, windowSeconds)) {
            throw new BusinessException(429, "请求过于频繁，请稍后再试");
        }
    }

    private String keyPart(String value) {
        if (value == null || value.isBlank()) {
            return "unknown";
        }
        String trimmed = value.trim();
        return trimmed.length() > 120 ? trimmed.substring(0, 120) : trimmed;
    }
}
