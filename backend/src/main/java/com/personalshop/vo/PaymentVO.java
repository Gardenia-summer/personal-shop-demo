package com.personalshop.vo;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PaymentVO(
        String paymentNo,
        String orderNo,
        Long userId,
        String provider,
        String status,
        BigDecimal amount,
        LocalDateTime paidAt,
        String orderStatus
) {
}
