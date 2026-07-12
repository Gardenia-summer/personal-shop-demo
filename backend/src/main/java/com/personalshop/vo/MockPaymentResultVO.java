package com.personalshop.vo;

public record MockPaymentResultVO(
        PaymentVO payment,
        boolean idempotent,
        String resultMessage
) {
}
