package com.xishi.helper.security;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RedisRateLimitStoreTest {

    @Mock
    private StringRedisTemplate redisTemplate;

    @Test
    void delegatesAtomicWindowToRedisScript() {
        when(redisTemplate.execute(
                org.mockito.ArgumentMatchers.<RedisScript<Long>>any(),
                eq(List.of("rate-limit:login:ip:10.0.0.1")),
                eq("60"),
                eq("5")))
                .thenReturn(1L);
        RedisRateLimitStore store = new RedisRateLimitStore(redisTemplate);

        assertTrue(store.tryAcquire("login:ip:10.0.0.1", 5, 60));
    }

    @Test
    void deniedScriptResultRejectsRequest() {
        when(redisTemplate.execute(
                org.mockito.ArgumentMatchers.<RedisScript<Long>>any(),
                eq(List.of("rate-limit:sms:ip:10.0.0.1")),
                eq("3600"),
                eq("3")))
                .thenReturn(0L);
        RedisRateLimitStore store = new RedisRateLimitStore(redisTemplate);

        assertFalse(store.tryAcquire("sms:ip:10.0.0.1", 3, 3600));
    }
}
