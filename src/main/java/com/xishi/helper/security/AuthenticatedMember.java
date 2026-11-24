package com.xishi.helper.security;

import java.time.Instant;

public record AuthenticatedMember(
        Long memberId,
        String username,
        String role,
        String displayName,
        String customRole,
        Instant accessTokenExpiresAt) {
}
