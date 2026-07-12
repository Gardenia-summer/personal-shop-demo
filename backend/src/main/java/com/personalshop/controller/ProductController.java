package com.personalshop.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.validation.annotation.Validated;

import com.personalshop.common.ApiResponse;
import com.personalshop.common.PageResult;
import com.personalshop.service.ProductService;
import com.personalshop.vo.ProductCategoryVO;
import com.personalshop.vo.ProductVO;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

@Validated
@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping
    public ApiResponse<PageResult<ProductVO>> list(
            @RequestParam(defaultValue = "1") @Min(value = 1, message = "页码必须大于 0") long page,
            @RequestParam(defaultValue = "12")
            @Min(value = 1, message = "每页数量必须大于 0")
            @Max(value = 100, message = "每页数量不能超过 100") long size,
            @RequestParam(required = false)
            @Size(max = 100, message = "搜索关键词不能超过 100 个字符") String keyword,
            @RequestParam(required = false)
            @Positive(message = "分类 ID 必须大于 0") Long categoryId
    ) {
        return ApiResponse.success(
                productService.listOnSaleProducts(page, size, keyword, categoryId)
        );
    }

    @GetMapping("/categories")
    public ApiResponse<List<ProductCategoryVO>> categories() {
        return ApiResponse.success(productService.listEnabledCategories());
    }

    @GetMapping("/{id}")
    public ApiResponse<ProductVO> detail(
            @PathVariable @Positive(message = "商品 ID 必须大于 0") Long id
    ) {
        return ApiResponse.success(productService.getOnSaleProduct(id));
    }
}
