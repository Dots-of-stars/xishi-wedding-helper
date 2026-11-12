package com.xishi.helper.security;

import com.xishi.helper.TestMemberFactory;
import com.xishi.helper.entity.Member;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtServiceTest {

    private final JwtService jwtService = new JwtService(
            "test-only-jwt-secret-with-at-least-thirty-two-bytes-2026",
            60_000,
            120_000);

    @Test
    void accessTokenContainsMemberIdAndTokenVersion() {
        Member member = TestMemberFactory.member(9L, "bride", "OTHER", "伴郎小李");
        member.setCustomRoleTitle("伴郎");
        String token = jwtService.generateAccessToken(member);

        Claims claims = jwtService.parseAccessToken(token);

        assertEquals(9, ((Number) claims.get("member_id")).intValue());
        assertEquals("access", claims.get("token_use", String.class));
        assertEquals(1, ((Number) claims.get("ver")).intValue());
    }

    @Test
    void refreshTokenCannotBeUsedAsAccessToken() {
        Member member = TestMemberFactory.member(9L, "bride", "BRIDE", "新娘");
        String refreshToken = jwtService.generateRefreshToken(member);

        assertEquals("refresh", jwtService.parseRefreshToken(refreshToken).get("token_use", String.class));
        assertThrows(IllegalArgumentException.class, () -> jwtService.parseAccessToken(refreshToken));
    }
}
