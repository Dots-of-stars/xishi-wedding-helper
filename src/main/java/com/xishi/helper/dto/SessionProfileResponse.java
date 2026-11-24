package com.xishi.helper.dto;

import java.time.Instant;

public record SessionProfileResponse(
        Long memberId,
        String username,
        String role,
        String displayName,
        String customRole,
        Instant accessTokenExpiresAt) {
}
