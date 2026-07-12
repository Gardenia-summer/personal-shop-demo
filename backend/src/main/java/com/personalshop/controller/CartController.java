package com.personalshop.controller;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.personalshop.common.ApiResponse;
import com.personalshop.dto.CartAddRequest;
import com.personalshop.dto.CartUpdateRequest;
import com.personalshop.service.CartService;
import com.personalshop.vo.CartVO;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;

@Validated
@RestController
@RequestMapping("/api/cart")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @GetMapping
    public ApiResponse<CartVO> getCart() {
        return ApiResponse.success(cartService.getCurrentUserCart());
    }

    @PostMapping("/items")
    public ApiResponse<CartVO> addItem(@Valid @RequestBody CartAddRequest request) {
        return ApiResponse.success("商品已加入购物车", cartService.addItem(request));
    }

    @PutMapping("/items/{id}")
    public ApiResponse<CartVO> updateItem(
            @PathVariable @Positive(message = "购物车项 ID 必须大于 0") Long id,
            @Valid @RequestBody CartUpdateRequest request
    ) {
        return ApiResponse.success("购物车已更新", cartService.updateItem(id, request));
    }

    @DeleteMapping("/items/{id}")
    public ApiResponse<CartVO> deleteItem(
            @PathVariable @Positive(message = "购物车项 ID 必须大于 0") Long id
    ) {
        return ApiResponse.success("购物车商品已删除", cartService.deleteItem(id));
    }

    @DeleteMapping
    public ApiResponse<CartVO> clearCart() {
        return ApiResponse.success("购物车已清空", cartService.clearCart());
    }
}
