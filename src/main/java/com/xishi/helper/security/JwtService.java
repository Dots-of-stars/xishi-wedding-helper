package com.xishi.helper.security;

import com.xishi.helper.entity.Member;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

@Service
public class JwtService {

    private final SecretKey signingKey;
    private final long expirationMs;

    public JwtService(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.expiration-ms}") long expirationMs) {
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expirationMs = expirationMs;
    }

    public String generateToken(Member member) {
        return generateToken(
                member.getId(),
                member.getUsername(),
                member.getRole(),
                member.getName(),
                member.getCustomRoleTitle());
    }

    public String generateToken(Long memberId, String username, String role, String displayName) {
        return generateToken(memberId, username, role, displayName, null);
    }

    public String generateToken(
            Long memberId,
            String username,
            String role,
            String displayName,
            String customRole) {
        Instant issuedAt = Instant.now();
        Instant expiresAt = issuedAt.plusMillis(expirationMs);

        return Jwts.builder()
                .subject(role)
                .claim("member_id", memberId)
                .claim("username", username)
                .claim("role", role)
                .claim("display_name", displayName)
                .claim("custom_role", customRole == null ? "" : customRole)
                .issuedAt(Date.from(issuedAt))
                .expiration(Date.from(expiresAt))
                .signWith(signingKey)
                .compact();
    }

    public Claims parseToken(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public long getExpirationMs() {
        return expirationMs;
    }
}
