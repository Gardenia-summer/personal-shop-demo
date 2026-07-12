package com.personalshop.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record OrderCreateRequest(
        @NotNull(message = "收货地址不能为空")
        @Positive(message = "收货地址 ID 必须大于 0")
        Long addressId,

        @NotEmpty(message = "订单商品不能为空")
        @Size(max = 50, message = "单次订单最多包含 50 种商品")
        List<@Valid OrderCreateItemRequest> items
) {
}
