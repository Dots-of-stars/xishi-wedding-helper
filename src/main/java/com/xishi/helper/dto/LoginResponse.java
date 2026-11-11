package com.xishi.helper.dto;

public record LoginResponse(
        String token,
        String username,
        String role,
        String displayName,
        String customRole,
        long expiresIn) {
}
