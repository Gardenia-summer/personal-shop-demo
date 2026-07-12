package com.personalshop.controller;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.personalshop.common.ApiResponse;
import com.personalshop.common.PageResult;
import com.personalshop.dto.ProductCreateRequest;
import com.personalshop.dto.ProductStatusUpdateRequest;
import com.personalshop.dto.ProductStockUpdateRequest;
import com.personalshop.dto.ProductUpdateRequest;
import com.personalshop.service.ProductService;
import com.personalshop.vo.ProductVO;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

@Validated
@RestController
@RequestMapping("/api/admin/products")
public class AdminProductController {

    private final ProductService productService;

    public AdminProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping
    public ApiResponse<PageResult<ProductVO>> list(
            @RequestParam(defaultValue = "1") @Min(value = 1, message = "页码必须大于 0") long page,
            @RequestParam(defaultValue = "10")
            @Min(value = 1, message = "每页数量必须大于 0")
            @Max(value = 100, message = "每页数量不能超过 100") long size,
            @RequestParam(required = false)
            @Size(max = 100, message = "搜索关键词不能超过 100 个字符") String keyword,
            @RequestParam(required = false)
            @Size(max = 20, message = "商品状态不能超过 20 个字符") String status
    ) {
        return ApiResponse.success(
                productService.listAdminProducts(page, size, keyword, status)
        );
    }

    @GetMapping("/{id}")
    public ApiResponse<ProductVO> detail(
            @PathVariable @Positive(message = "商品 ID 必须大于 0") Long id
    ) {
        return ApiResponse.success(productService.getAdminProduct(id));
    }

    @PostMapping
    public ApiResponse<ProductVO> create(@Valid @RequestBody ProductCreateRequest request) {
        return ApiResponse.success("商品创建成功，当前状态为草稿", productService.createProduct(request));
    }

    @PutMapping("/{id}")
    public ApiResponse<ProductVO> update(
            @PathVariable @Positive(message = "商品 ID 必须大于 0") Long id,
            @Valid @RequestBody ProductUpdateRequest request
    ) {
        return ApiResponse.success("商品信息更新成功", productService.updateProduct(id, request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(
            @PathVariable @Positive(message = "商品 ID 必须大于 0") Long id
    ) {
        productService.deleteProduct(id);
        return ApiResponse.success("商品删除成功", null);
    }

    @PutMapping("/{id}/status")
    public ApiResponse<ProductVO> updateStatus(
            @PathVariable @Positive(message = "商品 ID 必须大于 0") Long id,
            @Valid @RequestBody ProductStatusUpdateRequest request
    ) {
        return ApiResponse.success(
                "商品状态更新成功",
                productService.updateProductStatus(id, request.status())
        );
    }

    @PutMapping("/{id}/stock")
    public ApiResponse<ProductVO> updateStock(
            @PathVariable @Positive(message = "商品 ID 必须大于 0") Long id,
            @Valid @RequestBody ProductStockUpdateRequest request
    ) {
        return ApiResponse.success(
                "商品库存更新成功",
                productService.updateProductStock(id, request.stock())
        );
    }
}
