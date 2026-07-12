package com.personalshop.vo;

import java.math.BigDecimal;

public record CartItemVO(
        Long id,
        Long productId,
        String productName,
        String productImage,
        BigDecimal unitPrice,
        Integer quantity,
        BigDecimal subtotal,
        Boolean selected,
        Integer stock,
        Boolean available,
        String productStatus
) {
}
