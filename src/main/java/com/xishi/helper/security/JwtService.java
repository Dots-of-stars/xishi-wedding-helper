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
import java.util.UUID;

@Service
public class JwtService {

    public static final String ACCESS_TOKEN = "access";
    public static final String REFRESH_TOKEN = "refresh";

    private final SecretKey signingKey;
    private final long accessExpirationMs;
    private final long refreshExpirationMs;

    public JwtService(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.expiration-ms}") long accessExpirationMs,
            @Value("${app.jwt.refresh-expiration-ms}") long refreshExpirationMs) {
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.accessExpirationMs = accessExpirationMs;
        this.refreshExpirationMs = refreshExpirationMs;
    }

    public String generateAccessToken(Member member) {
        return generateToken(member, ACCESS_TOKEN, accessExpirationMs);
    }

    public String generateRefreshToken(Member member) {
        return generateToken(member, REFRESH_TOKEN, refreshExpirationMs);
    }

    public Claims parseAccessToken(String token) {
        return parseTokenOfType(token, ACCESS_TOKEN);
    }

    public Claims parseRefreshToken(String token) {
        return parseTokenOfType(token, REFRESH_TOKEN);
    }

    public long getAccessExpirationMs() {
        return accessExpirationMs;
    }

    public long getRefreshExpirationMs() {
        return refreshExpirationMs;
    }

    private String generateToken(Member member, String tokenUse, long expirationMs) {
        Instant issuedAt = Instant.now();
        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .subject(member.getUsername())
                .claim("member_id", member.getId())
                .claim("token_use", tokenUse)
                .claim("ver", member.getTokenVersion())
                .issuedAt(Date.from(issuedAt))
                .expiration(Date.from(issuedAt.plusMillis(expirationMs)))
                .signWith(signingKey)
                .compact();
    }

    private Claims parseTokenOfType(String token, String expectedType) {
        Claims claims = Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
        if (!expectedType.equals(claims.get("token_use", String.class))) {
            throw new IllegalArgumentException("Unexpected JWT type");
        }
        return claims;
    }
}
