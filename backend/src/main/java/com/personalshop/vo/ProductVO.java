package com.personalshop.vo;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ProductVO(
        Long id,
        String name,
        String subtitle,
        String description,
        Long categoryId,
        String categoryName,
        BigDecimal price,
        Integer stock,
        String coverImage,
        String status,
        Integer sort,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
