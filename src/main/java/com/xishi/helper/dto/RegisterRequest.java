package com.xishi.helper.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "账号不能为空")
        @Pattern(regexp = "^[A-Za-z0-9_]{3,30}$", message = "账号需为 3-30 位字母、数字或下划线")
        String username,

        @NotBlank(message = "显示姓名不能为空")
        @Size(max = 50, message = "显示姓名不能超过 50 个字符")
        String displayName,

        @NotBlank(message = "角色不能为空")
        String role,

        @Size(max = 50, message = "自定义身份不能超过 50 个字符")
        String customRole,

        @NotBlank(message = "手机号不能为空")
        @Pattern(regexp = "^1[3-9]\\d{9}$", message = "请输入正确的手机号")
        String phone,

        @NotBlank(message = "验证码不能为空")
        @Pattern(regexp = "^\\d{6}$", message = "验证码必须为 6 位数字")
        String smsCode,

        @NotBlank(message = "密码不能为空")
        @Size(min = 6, max = 72, message = "密码长度必须为 6-72 个字符")
        String password
) {
}
