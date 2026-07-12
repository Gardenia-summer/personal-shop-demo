package com.personalshop.service;

import com.personalshop.common.PageResult;
import com.personalshop.dto.OrderCreateRequest;
import com.personalshop.dto.OrderShipRequest;
import com.personalshop.vo.OrderCreateVO;
import com.personalshop.vo.OrderDetailVO;
import com.personalshop.vo.OrderSummaryVO;

public interface OrderService {

    OrderCreateVO createOrder(OrderCreateRequest request);

    PageResult<OrderSummaryVO> listCurrentUserOrders(long page, long size, String status);

    OrderDetailVO getCurrentUserOrder(String orderNo);

    OrderDetailVO cancelCurrentUserOrder(String orderNo);

    OrderDetailVO confirmCurrentUserOrder(String orderNo);

    PageResult<OrderSummaryVO> listAdminOrders(
            long page,
            long size,
            String status,
            String orderNo
    );

    OrderDetailVO getAdminOrder(String orderNo);

    OrderDetailVO shipAdminOrder(String orderNo, OrderShipRequest request);
}
