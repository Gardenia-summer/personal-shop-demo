package com.personalshop.enums;

import java.util.Locale;

public enum OrderStatus {
    PENDING_PAYMENT,
    PAID,
    SHIPPED,
    COMPLETED,
    CANCELLED,
    REFUNDED;

    public static OrderStatus parse(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("订单状态不能为空");
        }

        try {
            return OrderStatus.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException(
                    "订单状态仅支持 PENDING_PAYMENT、PAID、SHIPPED、COMPLETED、CANCELLED、REFUNDED"
            );
        }
    }
}
