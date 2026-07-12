package com.personalshop.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AddressRequest(
        @NotBlank(message = "收货人姓名不能为空")
        @Size(max = 50, message = "收货人姓名不能超过 50 个字符")
        String receiverName,

        @NotBlank(message = "收货人手机号不能为空")
        @Size(min = 5, max = 20, message = "收货人手机号长度必须为 5-20 个字符")
        String receiverPhone,

        @NotBlank(message = "省份不能为空")
        @Size(max = 50, message = "省份不能超过 50 个字符")
        String province,

        @NotBlank(message = "城市不能为空")
        @Size(max = 50, message = "城市不能超过 50 个字符")
        String city,

        @NotBlank(message = "区县不能为空")
        @Size(max = 50, message = "区县不能超过 50 个字符")
        String district,

        @NotBlank(message = "详细地址不能为空")
        @Size(max = 255, message = "详细地址不能超过 255 个字符")
        String detailAddress,

        Boolean isDefault
) {
}
