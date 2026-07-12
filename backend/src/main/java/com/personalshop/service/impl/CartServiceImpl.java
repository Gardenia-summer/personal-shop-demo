package com.personalshop.service.impl;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.personalshop.dto.CartAddRequest;
import com.personalshop.dto.CartUpdateRequest;
import com.personalshop.entity.CartItem;
import com.personalshop.entity.Product;
import com.personalshop.enums.ProductStatus;
import com.personalshop.exception.BusinessException;
import com.personalshop.mapper.CartItemMapper;
import com.personalshop.mapper.ProductMapper;
import com.personalshop.service.CartService;
import com.personalshop.util.SecurityUtils;
import com.personalshop.vo.CartItemVO;
import com.personalshop.vo.CartVO;

@Service
public class CartServiceImpl implements CartService {

    private static final int MAX_ITEM_QUANTITY = 999;

    private final CartItemMapper cartItemMapper;
    private final ProductMapper productMapper;

    public CartServiceImpl(CartItemMapper cartItemMapper, ProductMapper productMapper) {
        this.cartItemMapper = cartItemMapper;
        this.productMapper = productMapper;
    }

    @Override
    public CartVO getCurrentUserCart() {
        Long userId = SecurityUtils.getCurrentUserId();
        List<CartItem> cartItems = cartItemMapper.selectList(Wrappers.<CartItem>lambdaQuery()
                .eq(CartItem::getUserId, userId)
                .orderByDesc(CartItem::getUpdatedAt)
                .orderByDesc(CartItem::getId));
        Map<Long, Product> products = loadProducts(cartItems);

        List<CartItemVO> items = cartItems.stream()
                .map(item -> toCartItemVO(item, products.get(item.getProductId())))
                .toList();
        int totalQuantity = items.stream()
                .mapToInt(CartItemVO::quantity)
                .sum();
        int selectedQuantity = items.stream()
                .filter(CartItemVO::selected)
                .mapToInt(CartItemVO::quantity)
                .sum();
        BigDecimal selectedAmount = items.stream()
                .filter(CartItemVO::selected)
                .map(CartItemVO::subtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new CartVO(items, totalQuantity, selectedQuantity, selectedAmount);
    }

    @Override
    @Transactional
    public CartVO addItem(CartAddRequest request) {
        Long userId = SecurityUtils.getCurrentUserId();
        Product product = getOnSaleProduct(request.productId());

        CartItem existing = cartItemMapper.selectOne(Wrappers.<CartItem>lambdaQuery()
                .eq(CartItem::getUserId, userId)
                .eq(CartItem::getProductId, request.productId()));
        int quantity = request.quantity();
        if (existing != null) {
            long accumulated = (long) existing.getQuantity() + request.quantity();
            if (accumulated > MAX_ITEM_QUANTITY) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "单个商品数量不能超过 999");
            }
            quantity = (int) accumulated;
        }
        validateStock(product, quantity);

        if (existing == null) {
            CartItem cartItem = new CartItem();
            cartItem.setUserId(userId);
            cartItem.setProductId(request.productId());
            cartItem.setQuantity(quantity);
            cartItem.setSelected(1);
            cartItem.setDeleted(0);
            cartItemMapper.insert(cartItem);
        } else {
            existing.setQuantity(quantity);
            existing.setSelected(1);
            cartItemMapper.updateById(existing);
        }

        return getCurrentUserCart();
    }

    @Override
    @Transactional
    public CartVO updateItem(Long itemId, CartUpdateRequest request) {
        if (request.quantity() == null && request.selected() == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "数量和选中状态至少需要提供一项");
        }

        Long userId = SecurityUtils.getCurrentUserId();
        CartItem cartItem = getOwnedCartItem(itemId, userId);
        if (request.quantity() != null || Boolean.TRUE.equals(request.selected())) {
            Product product = getOnSaleProduct(cartItem.getProductId());
            int quantity = request.quantity() == null ? cartItem.getQuantity() : request.quantity();
            validateStock(product, quantity);
        }

        if (request.quantity() != null) {
            cartItem.setQuantity(request.quantity());
        }
        if (request.selected() != null) {
            cartItem.setSelected(Boolean.TRUE.equals(request.selected()) ? 1 : 0);
        }
        cartItemMapper.updateById(cartItem);
        return getCurrentUserCart();
    }

    @Override
    @Transactional
    public CartVO deleteItem(Long itemId) {
        Long userId = SecurityUtils.getCurrentUserId();
        CartItem cartItem = getOwnedCartItem(itemId, userId);
        cartItemMapper.deleteById(cartItem.getId());
        return getCurrentUserCart();
    }

    @Override
    @Transactional
    public CartVO clearCart() {
        Long userId = SecurityUtils.getCurrentUserId();
        cartItemMapper.delete(Wrappers.<CartItem>lambdaQuery()
                .eq(CartItem::getUserId, userId));
        return getCurrentUserCart();
    }

    private CartItem getOwnedCartItem(Long itemId, Long userId) {
        CartItem cartItem = cartItemMapper.selectOne(Wrappers.<CartItem>lambdaQuery()
                .eq(CartItem::getId, itemId)
                .eq(CartItem::getUserId, userId));
        if (cartItem == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "购物车项不存在");
        }
        return cartItem;
    }

    private Product getOnSaleProduct(Long productId) {
        Product product = productMapper.selectOne(Wrappers.<Product>lambdaQuery()
                .eq(Product::getId, productId)
                .eq(Product::getStatus, ProductStatus.ON_SALE.name()));
        if (product == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "商品不存在或未上架");
        }
        return product;
    }

    private void validateStock(Product product, int quantity) {
        if (quantity < 1) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "商品数量必须大于 0");
        }
        if (product.getStock() < quantity) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "商品库存不足");
        }
    }

    private Map<Long, Product> loadProducts(List<CartItem> cartItems) {
        Set<Long> productIds = cartItems.stream()
                .map(CartItem::getProductId)
                .collect(Collectors.toSet());
        if (productIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return productMapper.selectByIds(productIds).stream()
                .collect(Collectors.toMap(Product::getId, product -> product));
    }

    private CartItemVO toCartItemVO(CartItem item, Product product) {
        boolean onSale = product != null && ProductStatus.ON_SALE.name().equals(product.getStatus());
        boolean available = onSale
                && product.getStock() > 0
                && product.getStock() >= item.getQuantity();
        BigDecimal unitPrice = product == null ? BigDecimal.ZERO : product.getPrice();
        BigDecimal subtotal = unitPrice.multiply(BigDecimal.valueOf(item.getQuantity()));

        return new CartItemVO(
                item.getId(),
                item.getProductId(),
                product == null ? "商品已失效" : product.getName(),
                product == null ? null : product.getCoverImage(),
                unitPrice,
                item.getQuantity(),
                subtotal,
                item.getSelected() == 1 && available,
                product == null ? 0 : product.getStock(),
                available,
                product == null ? "UNAVAILABLE" : product.getStatus()
        );
    }
}
