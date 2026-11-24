package com.xishi.helper.security;

import com.xishi.helper.exception.BusinessException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RateLimitServiceTest {

    @Test
    void publicAiLimitIsScopedByClientIp() {
        RateLimitProperties properties = new RateLimitProperties();
        properties.setPublicAiPerMinute(2);
        properties.setPublicAiPerDay(100);
        RateLimitService service = new RateLimitService(
                properties,
                new InMemoryRateLimitStore());

        assertDoesNotThrow(() -> service.checkPublicAi("10.0.0.1"));
        assertDoesNotThrow(() -> service.checkPublicAi("10.0.0.1"));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> service.checkPublicAi("10.0.0.1"));
        assertEquals(429, exception.getCode());
        assertDoesNotThrow(() -> service.checkPublicAi("10.0.0.2"));
    }

    @Test
    void loginLimitAppliesToIpAndAccountIndependently() {
        RateLimitProperties properties = new RateLimitProperties();
        properties.setLoginPerMinutePerIp(10);
        properties.setLoginPerFiveMinutesPerAccount(2);
        RateLimitService service = new RateLimitService(
                properties,
                new InMemoryRateLimitStore());

        assertDoesNotThrow(() -> service.checkLogin("10.0.0.1", "groom"));
        assertDoesNotThrow(() -> service.checkLogin("10.0.0.2", "groom"));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> service.checkLogin("10.0.0.3", "groom"));
        assertEquals(429, exception.getCode());
    }

    @Test
    void smsLimitAppliesToPhoneToPreventSmsBombing() {
        RateLimitProperties properties = new RateLimitProperties();
        properties.setSmsPerPhone(2);
        properties.setSmsPerIp(100);
        RateLimitService service = new RateLimitService(
                properties,
                new InMemoryRateLimitStore());

        assertDoesNotThrow(() -> service.checkSmsCode("10.0.0.1", "13800138000"));
        assertDoesNotThrow(() -> service.checkSmsCode("10.0.0.2", "13800138000"));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> service.checkSmsCode("10.0.0.3", "13800138000"));
        assertEquals(429, exception.getCode());
    }

    @Test
    void feedbackLimitIsScopedByMember() {
        RateLimitProperties properties = new RateLimitProperties();
        properties.setFeedbackPerMinute(2);
        properties.setFeedbackPerDay(20);
        RateLimitService service = new RateLimitService(
                properties,
                new InMemoryRateLimitStore());

        assertDoesNotThrow(() -> service.checkFeedback(2L));
        assertDoesNotThrow(() -> service.checkFeedback(2L));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> service.checkFeedback(2L));
        assertEquals(429, exception.getCode());
        assertDoesNotThrow(() -> service.checkFeedback(3L));
    }
}
