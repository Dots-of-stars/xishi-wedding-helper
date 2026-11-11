package com.xishi.helper.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PublicChatRequest(
        @NotBlank(message = "请输入您想咨询的问题")
        @Size(max = 300, message = "问题内容不能超过 300 个字符")
        String message
) {
}
