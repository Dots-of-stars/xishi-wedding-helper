package com.xishi.helper.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record CreateTaskRequest(
        @NotBlank(message = "任务标题不能为空")
        @Size(max = 255, message = "任务标题不能超过 255 个字符")
        String title,

        String ownerName,

        LocalDateTime dueTime
) {
    public CreateTaskRequest(String title, String ownerName) {
        this(title, ownerName, null);
    }
}
