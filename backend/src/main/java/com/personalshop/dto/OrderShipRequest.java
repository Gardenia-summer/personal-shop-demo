package com.personalshop.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record OrderShipRequest(
        @NotBlank(message = "物流公司不能为空")
        @Size(max = 100, message = "物流公司不能超过 100 个字符")
        String shippingCompany,

        @NotBlank(message = "物流单号不能为空")
        @Size(max = 100, message = "物流单号不能超过 100 个字符")
        String trackingNo
) {
}
