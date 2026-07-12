package com.personalshop.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record CartUpdateRequest(
        @Min(value = 1, message = "商品数量必须大于 0")
        @Max(value = 999, message = "单个商品数量不能超过 999")
        Integer quantity,
        Boolean selected
) {
}
