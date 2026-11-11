package com.xishi.helper.security;

import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class JwtServiceTest {

    private final JwtService jwtService = new JwtService(
            "test-only-jwt-secret-with-at-least-thirty-two-bytes-2026",
            60_000);

    @Test
    void tokenContainsRoleAndDisplayName() {
        String token = jwtService.generateToken(9L, "bride", "OTHER", "伴郎小李", "伴郎");

        Claims claims = jwtService.parseToken(token);

        assertEquals("bride", claims.get("username", String.class));
        assertEquals("OTHER", claims.get("role", String.class));
        assertEquals("伴郎小李", claims.get("display_name", String.class));
        assertEquals("伴郎", claims.get("custom_role", String.class));
        assertEquals(9, ((Number) claims.get("member_id")).intValue());
    }
}
