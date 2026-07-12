package com.personalshop.vo;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record OrderDetailVO(
        String orderNo,
        Long userId,
        String username,
        String status,
        BigDecimal totalAmount,
        BigDecimal payAmount,
        String receiverName,
        String receiverPhone,
        String receiverAddress,
        String shippingCompany,
        String trackingNo,
        String paymentNo,
        String paymentProvider,
        String paymentStatus,
        LocalDateTime paidAt,
        LocalDateTime shippedAt,
        LocalDateTime completedAt,
        LocalDateTime cancelledAt,
        LocalDateTime createdAt,
        List<OrderItemVO> items
) {
}
