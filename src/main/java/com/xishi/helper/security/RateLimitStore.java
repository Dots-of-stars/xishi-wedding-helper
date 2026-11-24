package com.xishi.helper.security;

public interface RateLimitStore {
    boolean tryAcquire(String key, int limit, long windowSeconds);
}
