package com.xishi.helper.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateFeedbackRequest(
        @Size(max = 100, message = "页面地址不能超过 100 个字符")
        String page,

        @Min(value = 1, message = "评分必须为 1-5 分")
        @Max(value = 5, message = "评分必须为 1-5 分")
        Integer rating,

        @NotBlank(message = "反馈内容不能为空")
        @Size(max = 1000, message = "反馈内容不能超过 1000 个字符")
        String message
) {
}
