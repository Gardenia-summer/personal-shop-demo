package com.personalshop.vo;

public record AddressVO(
        Long id,
        String receiverName,
        String receiverPhone,
        String province,
        String city,
        String district,
        String detailAddress,
        Boolean isDefault
) {
}
