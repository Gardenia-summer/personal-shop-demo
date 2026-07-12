package com.personalshop.service.impl;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.personalshop.dto.MockPaymentRequest;
import com.personalshop.entity.InventoryLog;
import com.personalshop.entity.OrderItem;
import com.personalshop.entity.Payment;
import com.personalshop.entity.Product;
import com.personalshop.entity.ShopOrder;
import com.personalshop.enums.InventoryChangeType;
import com.personalshop.enums.OrderStatus;
import com.personalshop.enums.PaymentNotifyType;
import com.personalshop.enums.PaymentProvider;
import com.personalshop.enums.PaymentStatus;
import com.personalshop.exception.BusinessException;
import com.personalshop.mapper.InventoryLogMapper;
import com.personalshop.mapper.OrderItemMapper;
import com.personalshop.mapper.PaymentMapper;
import com.personalshop.mapper.ProductMapper;
import com.personalshop.mapper.ShopOrderMapper;
import com.personalshop.vo.MockPaymentResultVO;
import com.personalshop.vo.PaymentVO;

@Service
public class MockPaymentProcessor {

    private final PaymentMapper paymentMapper;
    private final ShopOrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final ProductMapper productMapper;
    private final InventoryLogMapper inventoryLogMapper;
    private final PaymentNotifyLogWriter notifyLogWriter;

    public MockPaymentProcessor(
            PaymentMapper paymentMapper,
            ShopOrderMapper orderMapper,
            OrderItemMapper orderItemMapper,
            ProductMapper productMapper,
            InventoryLogMapper inventoryLogMapper,
            PaymentNotifyLogWriter notifyLogWriter
    ) {
        this.paymentMapper = paymentMapper;
        this.orderMapper = orderMapper;
        this.orderItemMapper = orderItemMapper;
        this.productMapper = productMapper;
        this.inventoryLogMapper = inventoryLogMapper;
        this.notifyLogWriter = notifyLogWriter;
    }

    @Transactional
    public MockPaymentResultVO processSuccess(Long userId, MockPaymentRequest request) {
        LockedPaymentContext context = lockAndValidate(userId, request);
        Payment payment = context.payment();
        ShopOrder order = context.order();

        if (OrderStatus.CANCELLED.name().equals(order.getStatus())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "已取消订单不能支付成功");
        }
        if (PaymentStatus.SUCCESS.name().equals(payment.getStatus())) {
            if (!OrderStatus.PAID.name().equals(order.getStatus())) {
                throw new BusinessException(HttpStatus.CONFLICT, "支付单与订单状态不一致");
            }
            String message = "支付成功通知已处理，本次为幂等返回";
            notifyLogWriter.recordSuccess(
                    payment,
                    PaymentNotifyType.MOCK_SUCCESS,
                    request,
                    message
            );
            return result(payment, order, true, message);
        }
        if (PaymentStatus.CLOSED.name().equals(payment.getStatus())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "支付单已关闭");
        }
        if (!Set.of(
                PaymentStatus.INIT.name(),
                PaymentStatus.FAILED.name(),
                PaymentStatus.TIMEOUT.name()
        ).contains(payment.getStatus())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "当前支付状态不能处理成功通知");
        }
        if (!OrderStatus.PENDING_PAYMENT.name().equals(order.getStatus())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "当前订单状态不能支付");
        }

        Map<Long, Integer> quantities = loadOrderQuantities(order);
        Map<Long, Product> lockedProducts = lockProducts(quantities.keySet());
        validateStocks(quantities, lockedProducts);
        deductStocks(order, quantities, lockedProducts);

        LocalDateTime paidAt = LocalDateTime.now();
        payment.setStatus(PaymentStatus.SUCCESS.name());
        payment.setPaidAt(paidAt);
        paymentMapper.updateById(payment);

        order.setStatus(OrderStatus.PAID.name());
        order.setPaidAt(paidAt);
        orderMapper.updateById(order);

        String message = "MockPay 支付成功";
        notifyLogWriter.recordSuccess(
                payment,
                PaymentNotifyType.MOCK_SUCCESS,
                request,
                message
        );
        return result(payment, order, false, message);
    }

    @Transactional
    public MockPaymentResultVO processFail(Long userId, MockPaymentRequest request) {
        return processNonSuccess(
                userId,
                request,
                PaymentStatus.FAILED,
                PaymentNotifyType.MOCK_FAIL,
                "MockPay 支付失败"
        );
    }

    @Transactional
    public MockPaymentResultVO processTimeout(Long userId, MockPaymentRequest request) {
        return processNonSuccess(
                userId,
                request,
                PaymentStatus.TIMEOUT,
                PaymentNotifyType.MOCK_TIMEOUT,
                "MockPay 支付超时"
        );
    }

    private MockPaymentResultVO processNonSuccess(
            Long userId,
            MockPaymentRequest request,
            PaymentStatus targetStatus,
            PaymentNotifyType notifyType,
            String message
    ) {
        LockedPaymentContext context = lockAndValidate(userId, request);
        Payment payment = context.payment();
        ShopOrder order = context.order();

        if (OrderStatus.CANCELLED.name().equals(order.getStatus())
                || PaymentStatus.CLOSED.name().equals(payment.getStatus())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "订单或支付单已关闭");
        }
        if (targetStatus.name().equals(payment.getStatus())) {
            String idempotentMessage = message + "通知已处理，本次为幂等返回";
            notifyLogWriter.recordSuccess(payment, notifyType, request, idempotentMessage);
            return result(payment, order, true, idempotentMessage);
        }
        if (!PaymentStatus.INIT.name().equals(payment.getStatus())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "当前支付状态不能处理该通知");
        }
        if (!OrderStatus.PENDING_PAYMENT.name().equals(order.getStatus())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "当前订单状态不能处理该支付通知");
        }

        payment.setStatus(targetStatus.name());
        paymentMapper.updateById(payment);
        notifyLogWriter.recordSuccess(payment, notifyType, request, message);
        return result(payment, order, false, message);
    }

    private LockedPaymentContext lockAndValidate(Long userId, MockPaymentRequest request) {
        Payment payment = paymentMapper.selectOne(Wrappers.<Payment>lambdaQuery()
                .eq(Payment::getPaymentNo, request.paymentNo())
                .eq(Payment::getUserId, userId)
                .last("FOR UPDATE"));
        if (payment == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "支付记录不存在");
        }
        if (!PaymentProvider.MOCK.name().equals(payment.getProvider())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "该支付单不是 MockPay 支付单");
        }

        ShopOrder order = orderMapper.selectOne(Wrappers.<ShopOrder>lambdaQuery()
                .eq(ShopOrder::getOrderNo, payment.getOrderNo())
                .eq(ShopOrder::getUserId, userId)
                .last("FOR UPDATE"));
        if (order == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "关联订单不存在");
        }
        validateAmount(request.amount(), payment.getAmount(), order.getPayAmount());
        return new LockedPaymentContext(payment, order);
    }

    private void validateAmount(
            BigDecimal requestAmount,
            BigDecimal paymentAmount,
            BigDecimal orderAmount
    ) {
        if (paymentAmount.compareTo(orderAmount) != 0) {
            throw new BusinessException(HttpStatus.CONFLICT, "支付单金额与订单金额不一致");
        }
        if (requestAmount.compareTo(paymentAmount) != 0) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "通知金额与支付单金额不一致");
        }
    }

    private Map<Long, Integer> loadOrderQuantities(ShopOrder order) {
        List<OrderItem> items = orderItemMapper.selectList(Wrappers.<OrderItem>lambdaQuery()
                .eq(OrderItem::getOrderId, order.getId())
                .orderByAsc(OrderItem::getProductId));
        if (items.isEmpty()) {
            throw new BusinessException(HttpStatus.CONFLICT, "订单没有商品明细");
        }
        return items.stream().collect(Collectors.toMap(
                OrderItem::getProductId,
                OrderItem::getQuantity,
                Integer::sum,
                LinkedHashMap::new
        ));
    }

    private Map<Long, Product> lockProducts(Set<Long> productIds) {
        Map<Long, Product> products = new LinkedHashMap<>();
        for (Long productId : new TreeSet<>(productIds)) {
            Product product = productMapper.selectOne(Wrappers.<Product>lambdaQuery()
                    .eq(Product::getId, productId)
                    .last("FOR UPDATE"));
            if (product == null) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "订单商品不存在：" + productId);
            }
            products.put(productId, product);
        }
        return products;
    }

    private void validateStocks(Map<Long, Integer> quantities, Map<Long, Product> products) {
        for (Map.Entry<Long, Integer> entry : quantities.entrySet()) {
            Product product = products.get(entry.getKey());
            if (product.getStock() < entry.getValue()) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "商品库存不足：" + product.getName());
            }
        }
    }

    private void deductStocks(
            ShopOrder order,
            Map<Long, Integer> quantities,
            Map<Long, Product> products
    ) {
        for (Long productId : new TreeSet<>(quantities.keySet())) {
            Product product = products.get(productId);
            int quantity = quantities.get(productId);
            int stockBefore = product.getStock();
            int stockAfter = stockBefore - quantity;
            int updated = productMapper.update(null, Wrappers.<Product>lambdaUpdate()
                    .eq(Product::getId, productId)
                    .eq(Product::getStock, stockBefore)
                    .set(Product::getStock, stockAfter));
            if (updated != 1) {
                throw new BusinessException(HttpStatus.CONFLICT, "商品库存发生变化，请重新支付");
            }

            InventoryLog inventoryLog = new InventoryLog();
            inventoryLog.setProductId(productId);
            inventoryLog.setOrderNo(order.getOrderNo());
            inventoryLog.setChangeType(InventoryChangeType.PAYMENT_DEDUCT.name());
            inventoryLog.setChangeQuantity(-quantity);
            inventoryLog.setStockBefore(stockBefore);
            inventoryLog.setStockAfter(stockAfter);
            inventoryLog.setRemark("MockPay 支付成功扣减库存");
            inventoryLog.setDeleted(0);
            inventoryLogMapper.insert(inventoryLog);
        }
    }

    private MockPaymentResultVO result(
            Payment payment,
            ShopOrder order,
            boolean idempotent,
            String message
    ) {
        return new MockPaymentResultVO(
                toPaymentVO(payment, order),
                idempotent,
                message
        );
    }

    private PaymentVO toPaymentVO(Payment payment, ShopOrder order) {
        return new PaymentVO(
                payment.getPaymentNo(),
                payment.getOrderNo(),
                payment.getUserId(),
                payment.getProvider(),
                payment.getStatus(),
                payment.getAmount(),
                payment.getPaidAt(),
                order.getStatus()
        );
    }

    private record LockedPaymentContext(Payment payment, ShopOrder order) {
    }
}
