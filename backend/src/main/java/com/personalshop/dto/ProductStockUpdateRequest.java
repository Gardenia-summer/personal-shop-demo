package com.personalshop.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record ProductStockUpdateRequest(
        @NotNull(message = "商品库存不能为空")
        @Min(value = 0, message = "商品库存不能小于 0")
        Integer stock
) {
}
