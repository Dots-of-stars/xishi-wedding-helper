package com.xishi.helper.security;

import com.xishi.helper.dto.AuthSessionResult;
import com.xishi.helper.dto.LoginResponse;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
public class AuthCookieService {

    private final String cookieName;
    private final boolean secure;

    public AuthCookieService(
            @Value("${app.jwt.refresh-cookie-name:wedding_refresh}") String cookieName,
            @Value("${app.jwt.refresh-cookie-secure:false}") boolean secure) {
        this.cookieName = cookieName;
        this.secure = secure;
    }

    public ResponseEntity<LoginResponse> withRefreshCookie(
            ResponseEntity.BodyBuilder builder,
            AuthSessionResult session) {
        return builder
                .header(HttpHeaders.SET_COOKIE, refreshCookie(session).toString())
                .body(session.profile());
    }

    public <T> ResponseEntity<T> withClearedRefreshCookie(
            ResponseEntity.BodyBuilder builder,
            T body) {
        return builder
                .header(HttpHeaders.SET_COOKIE, expiredCookie().toString())
                .body(body);
    }

    public String readRefreshToken(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        for (Cookie cookie : cookies) {
            if (cookieName.equals(cookie.getName())
                    && cookie.getValue() != null
                    && !cookie.getValue().isBlank()) {
                return cookie.getValue();
            }
        }
        return null;
    }

    private ResponseCookie refreshCookie(AuthSessionResult session) {
        return ResponseCookie.from(cookieName, session.refreshToken())
                .httpOnly(true)
                .secure(secure)
                .sameSite("Strict")
                .path("/api/auth")
                .maxAge(Duration.ofSeconds(session.refreshExpiresInSeconds()))
                .build();
    }

    private ResponseCookie expiredCookie() {
        return ResponseCookie.from(cookieName, "")
                .httpOnly(true)
                .secure(secure)
                .sameSite("Strict")
                .path("/api/auth")
                .maxAge(Duration.ZERO)
                .build();
    }
}
