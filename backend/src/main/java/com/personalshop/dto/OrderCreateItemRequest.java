package com.personalshop.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record OrderCreateItemRequest(
        @NotNull(message = "商品 ID 不能为空")
        @Positive(message = "商品 ID 必须大于 0")
        Long productId,

        @NotNull(message = "商品数量不能为空")
        @Min(value = 1, message = "商品数量必须大于 0")
        @Max(value = 999, message = "单个商品数量不能超过 999")
        Integer quantity
) {
}
