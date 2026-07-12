package com.personalshop.vo;

import java.math.BigDecimal;

public record OrderCreateVO(
        String orderNo,
        String paymentNo,
        BigDecimal payAmount
) {
}
