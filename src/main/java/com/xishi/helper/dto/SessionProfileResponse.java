package com.xishi.helper.dto;

public record SessionProfileResponse(
        String username,
        String role,
        String displayName,
        String customRole) {
}
