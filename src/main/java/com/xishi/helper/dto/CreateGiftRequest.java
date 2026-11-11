package com.xishi.helper.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CreateGiftRequest(
        @NotBlank(message = "宾客姓名不能为空")
        @Size(max = 100, message = "宾客姓名不能超过 100 个字符")
        String guestName,

        @NotNull(message = "礼金金额不能为空")
        @DecimalMin(value = "0.01", message = "礼金金额必须大于 0")
        BigDecimal amount,

        @Size(max = 100, message = "关系备注不能超过 100 个字符")
        String relation
) {
}
