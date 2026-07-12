package com.personalshop.vo;

public record ProductCategoryVO(
        Long id,
        String name,
        Long parentId
) {
}
