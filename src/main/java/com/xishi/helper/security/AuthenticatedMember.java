package com.xishi.helper.security;

public record AuthenticatedMember(
        Long memberId,
        String username,
        String role,
        String displayName,
        String customRole) {
}
