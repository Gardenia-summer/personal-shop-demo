package com.personalshop.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record MockPaymentRequest(
        @NotBlank(message = "支付单号不能为空")
        @Size(max = 64, message = "支付单号不能超过 64 个字符")
        String paymentNo,

        @NotNull(message = "支付金额不能为空")
        @DecimalMin(value = "0.01", message = "支付金额必须大于 0")
        @Digits(integer = 8, fraction = 2, message = "支付金额最多支持 8 位整数和 2 位小数")
        BigDecimal amount
) {
}
