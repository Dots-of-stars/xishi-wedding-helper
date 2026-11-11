package com.xishi.helper.dto;

public record SendSmsCodeResponse(
        String message,
        long expiresIn,
        long retryAfter,
        String debugCode
) {
}
