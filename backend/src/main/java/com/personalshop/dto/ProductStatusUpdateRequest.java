package com.personalshop.dto;

import jakarta.validation.constraints.NotBlank;

public record ProductStatusUpdateRequest(
        @NotBlank(message = "商品状态不能为空") String status
) {
}
