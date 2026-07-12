package com.personalshop.vo;

import java.math.BigDecimal;

public record OrderItemVO(
        Long id,
        Long productId,
        String productName,
        String productImage,
        BigDecimal unitPrice,
        Integer quantity,
        BigDecimal subtotal
) {
}
