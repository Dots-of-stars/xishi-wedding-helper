package com.xishi.helper.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record UpdateTaskStatusRequest(
        @NotBlank(message = "任务状态不能为空")
        @Pattern(
                regexp = "^(?i:TODO|DOING|DONE)$",
                message = "任务状态必须为 TODO、DOING 或 DONE")
        String status
) {}
