package com.xishi.helper.dto;

import java.time.LocalDateTime;

public record FamilyActivityResponse(
        Long id,
        String actorName,
        String action,
        String summary,
        LocalDateTime createdAt
) {
}
