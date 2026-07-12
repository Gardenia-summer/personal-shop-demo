package com.personalshop.util;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.UUID;

public final class BusinessNoGenerator {

    private static final DateTimeFormatter TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS");

    private BusinessNoGenerator() {
    }

    public static String nextOrderNo() {
        return generate("ORD");
    }

    public static String nextPaymentNo() {
        return generate("PAY");
    }

    private static String generate(String prefix) {
        String randomPart = UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 12)
                .toUpperCase(Locale.ROOT);
        return prefix + LocalDateTime.now().format(TIME_FORMATTER) + randomPart;
    }
}
