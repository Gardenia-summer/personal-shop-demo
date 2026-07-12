package com.personalshop.service;

import com.personalshop.dto.CartAddRequest;
import com.personalshop.dto.CartUpdateRequest;
import com.personalshop.vo.CartVO;

public interface CartService {

    CartVO getCurrentUserCart();

    CartVO addItem(CartAddRequest request);

    CartVO updateItem(Long itemId, CartUpdateRequest request);

    CartVO deleteItem(Long itemId);

    CartVO clearCart();
}
