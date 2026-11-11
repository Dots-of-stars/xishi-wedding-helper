package com.xishi.helper.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record HostScriptRequest(
        @NotBlank(message = "游戏名称不能为空")
        @Size(max = 100, message = "游戏名称不能超过 100 个字符")
        String gameName,

        @NotBlank(message = "主持风格不能为空")
        @Pattern(
                regexp = "^(欢快热闹|走心催泪|高级唯美)$",
                message = "不支持该主持风格")
        String style,

        @Size(max = 500, message = "新人故事不能超过 500 个字符")
        String story,

        @Size(max = 1000, message = "游戏规则不能超过 1000 个字符")
        String rules
) {
}
