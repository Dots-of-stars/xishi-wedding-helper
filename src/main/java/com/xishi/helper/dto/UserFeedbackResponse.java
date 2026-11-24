package com.xishi.helper.dto;

import java.time.LocalDateTime;

public record UserFeedbackResponse(
        Long id,
        String actorName,
        String role,
        String page,
        Integer rating,
        String message,
        LocalDateTime createdAt
) {
}
