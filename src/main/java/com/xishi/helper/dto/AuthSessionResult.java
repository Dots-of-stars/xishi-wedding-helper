package com.xishi.helper.dto;

public record AuthSessionResult(
        LoginResponse profile,
        String refreshToken,
        long refreshExpiresInSeconds) {
}
