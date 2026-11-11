package com.xishi.helper.dto;

import java.time.LocalDateTime;

public record CreateTaskRequest(
        String title,
        String ownerName,
        LocalDateTime dueTime
) {
    public CreateTaskRequest(String title, String ownerName) {
        this(title, ownerName, null);
    }
}
