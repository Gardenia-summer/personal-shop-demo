package com.personalshop.vo;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record OrderSummaryVO(
        String orderNo,
        Long userId,
        String username,
        String status,
        BigDecimal totalAmount,
        BigDecimal payAmount,
        String paymentNo,
        Integer totalQuantity,
        Integer itemCount,
        String firstProductName,
        String firstProductImage,
        LocalDateTime createdAt
) {
}
