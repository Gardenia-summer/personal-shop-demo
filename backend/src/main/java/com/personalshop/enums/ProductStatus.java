package com.personalshop.enums;

import java.util.Locale;

public enum ProductStatus {
    DRAFT,
    ON_SALE,
    OFF_SALE;

    public static ProductStatus parse(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("商品状态不能为空");
        }

        try {
            return ProductStatus.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("商品状态仅支持 DRAFT、ON_SALE、OFF_SALE");
        }
    }
}
