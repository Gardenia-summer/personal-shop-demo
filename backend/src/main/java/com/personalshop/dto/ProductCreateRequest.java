package com.personalshop.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record ProductCreateRequest(
        @NotBlank(message = "商品名称不能为空")
        @Size(max = 150, message = "商品名称不能超过 150 个字符")
        String name,

        @Size(max = 255, message = "商品副标题不能超过 255 个字符")
        String subtitle,

        @Size(max = 20000, message = "商品描述不能超过 20000 个字符")
        String description,

        @NotNull(message = "商品分类不能为空")
        @Positive(message = "商品分类 ID 必须大于 0")
        Long categoryId,

        @NotNull(message = "商品价格不能为空")
        @DecimalMin(value = "0.00", message = "商品价格不能小于 0")
        @Digits(integer = 8, fraction = 2, message = "商品价格最多 8 位整数和 2 位小数")
        BigDecimal price,

        @NotNull(message = "商品库存不能为空")
        @Min(value = 0, message = "商品库存不能小于 0")
        Integer stock,

        @Size(max = 255, message = "商品图片 URL 不能超过 255 个字符")
        String coverImage,

        @Min(value = 0, message = "商品排序值不能小于 0")
        Integer sort
) {
}
