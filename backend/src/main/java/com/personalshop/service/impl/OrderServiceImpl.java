package com.personalshop.service.impl;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.personalshop.common.PageResult;
import com.personalshop.dto.OrderCreateItemRequest;
import com.personalshop.dto.OrderCreateRequest;
import com.personalshop.dto.OrderShipRequest;
import com.personalshop.entity.CartItem;
import com.personalshop.entity.OrderItem;
import com.personalshop.entity.Payment;
import com.personalshop.entity.Product;
import com.personalshop.entity.ShopOrder;
import com.personalshop.entity.User;
import com.personalshop.entity.UserAddress;
import com.personalshop.enums.OrderStatus;
import com.personalshop.enums.PaymentProvider;
import com.personalshop.enums.PaymentStatus;
import com.personalshop.enums.ProductStatus;
import com.personalshop.exception.BusinessException;
import com.personalshop.mapper.CartItemMapper;
import com.personalshop.mapper.OrderItemMapper;
import com.personalshop.mapper.PaymentMapper;
import com.personalshop.mapper.ProductMapper;
import com.personalshop.mapper.ShopOrderMapper;
import com.personalshop.mapper.UserAddressMapper;
import com.personalshop.mapper.UserMapper;
import com.personalshop.service.OrderService;
import com.personalshop.util.BusinessNoGenerator;
import com.personalshop.util.SecurityUtils;
import com.personalshop.vo.OrderCreateVO;
import com.personalshop.vo.OrderDetailVO;
import com.personalshop.vo.OrderItemVO;
import com.personalshop.vo.OrderSummaryVO;

@Service
public class OrderServiceImpl implements OrderService {

    private static final int MAX_ITEM_QUANTITY = 999;
    private static final BigDecimal MAX_ORDER_AMOUNT = new BigDecimal("99999999.99");

    private final ShopOrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final PaymentMapper paymentMapper;
    private final ProductMapper productMapper;
    private final UserAddressMapper addressMapper;
    private final CartItemMapper cartItemMapper;
    private final UserMapper userMapper;

    public OrderServiceImpl(
            ShopOrderMapper orderMapper,
            OrderItemMapper orderItemMapper,
            PaymentMapper paymentMapper,
            ProductMapper productMapper,
            UserAddressMapper addressMapper,
            CartItemMapper cartItemMapper,
            UserMapper userMapper
    ) {
        this.orderMapper = orderMapper;
        this.orderItemMapper = orderItemMapper;
        this.paymentMapper = paymentMapper;
        this.productMapper = productMapper;
        this.addressMapper = addressMapper;
        this.cartItemMapper = cartItemMapper;
        this.userMapper = userMapper;
    }

    @Override
    @Transactional
    public OrderCreateVO createOrder(OrderCreateRequest request) {
        Long userId = SecurityUtils.getCurrentUserId();
        UserAddress address = getOwnedAddress(request.addressId(), userId);
        LinkedHashMap<Long, Integer> requestedQuantities = mergeItems(request.items());
        Map<Long, Product> products = productMapper.selectByIds(requestedQuantities.keySet())
                .stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));

        List<PreparedOrderItem> preparedItems = requestedQuantities.entrySet().stream()
                .map(entry -> prepareItem(entry.getKey(), entry.getValue(), products.get(entry.getKey())))
                .toList();
        BigDecimal totalAmount = preparedItems.stream()
                .map(PreparedOrderItem::subtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (totalAmount.compareTo(MAX_ORDER_AMOUNT) > 0) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "订单金额超过系统限制");
        }

        String orderNo = BusinessNoGenerator.nextOrderNo();
        String paymentNo = BusinessNoGenerator.nextPaymentNo();

        ShopOrder order = new ShopOrder();
        order.setOrderNo(orderNo);
        order.setUserId(userId);
        order.setStatus(OrderStatus.PENDING_PAYMENT.name());
        order.setTotalAmount(totalAmount);
        order.setPayAmount(totalAmount);
        order.setReceiverName(address.getReceiverName());
        order.setReceiverPhone(address.getReceiverPhone());
        order.setReceiverAddress(toAddressSnapshot(address));
        order.setPaymentNo(paymentNo);
        order.setDeleted(0);
        orderMapper.insert(order);

        for (PreparedOrderItem preparedItem : preparedItems) {
            OrderItem orderItem = new OrderItem();
            orderItem.setOrderId(order.getId());
            orderItem.setOrderNo(orderNo);
            orderItem.setProductId(preparedItem.product().getId());
            orderItem.setProductNameSnapshot(preparedItem.product().getName());
            orderItem.setProductImageSnapshot(preparedItem.product().getCoverImage());
            orderItem.setUnitPriceSnapshot(preparedItem.product().getPrice());
            orderItem.setQuantity(preparedItem.quantity());
            orderItem.setSubtotal(preparedItem.subtotal());
            orderItem.setDeleted(0);
            orderItemMapper.insert(orderItem);
        }

        Payment payment = new Payment();
        payment.setPaymentNo(paymentNo);
        payment.setOrderNo(orderNo);
        payment.setUserId(userId);
        payment.setProvider(PaymentProvider.MOCK.name());
        payment.setStatus(PaymentStatus.INIT.name());
        payment.setAmount(totalAmount);
        payment.setDeleted(0);
        paymentMapper.insert(payment);

        cartItemMapper.delete(Wrappers.<CartItem>lambdaQuery()
                .eq(CartItem::getUserId, userId)
                .in(CartItem::getProductId, requestedQuantities.keySet()));

        return new OrderCreateVO(orderNo, paymentNo, totalAmount);
    }

    @Override
    public PageResult<OrderSummaryVO> listCurrentUserOrders(long page, long size, String status) {
        Long userId = SecurityUtils.getCurrentUserId();
        LambdaQueryWrapper<ShopOrder> query = Wrappers.<ShopOrder>lambdaQuery()
                .eq(ShopOrder::getUserId, userId);
        applyStatusFilter(query, status);
        return selectOrderPage(page, size, query);
    }

    @Override
    public OrderDetailVO getCurrentUserOrder(String orderNo) {
        Long userId = SecurityUtils.getCurrentUserId();
        return toOrderDetail(getOwnedOrder(orderNo, userId));
    }

    @Override
    @Transactional
    public OrderDetailVO cancelCurrentUserOrder(String orderNo) {
        Long userId = SecurityUtils.getCurrentUserId();
        ShopOrder order = getOwnedOrder(orderNo, userId);
        if (!OrderStatus.PENDING_PAYMENT.name().equals(order.getStatus())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "只有待支付订单可以取消");
        }

        LocalDateTime cancelledAt = LocalDateTime.now();
        int updated = orderMapper.update(null, Wrappers.<ShopOrder>lambdaUpdate()
                .eq(ShopOrder::getId, order.getId())
                .eq(ShopOrder::getStatus, OrderStatus.PENDING_PAYMENT.name())
                .set(ShopOrder::getStatus, OrderStatus.CANCELLED.name())
                .set(ShopOrder::getCancelledAt, cancelledAt));
        if (updated != 1) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "订单状态已变化，请刷新后重试");
        }

        paymentMapper.update(null, Wrappers.<Payment>lambdaUpdate()
                .eq(Payment::getPaymentNo, order.getPaymentNo())
                .eq(Payment::getStatus, PaymentStatus.INIT.name())
                .set(Payment::getStatus, PaymentStatus.CLOSED.name()));
        return toOrderDetail(getOwnedOrder(orderNo, userId));
    }

    @Override
    @Transactional
    public OrderDetailVO confirmCurrentUserOrder(String orderNo) {
        Long userId = SecurityUtils.getCurrentUserId();
        ShopOrder order = getOwnedOrder(orderNo, userId);
        if (OrderStatus.COMPLETED.name().equals(order.getStatus())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "订单已完成，请勿重复确认收货");
        }
        if (!OrderStatus.SHIPPED.name().equals(order.getStatus())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "只有已发货订单可以确认收货");
        }

        LocalDateTime completedAt = LocalDateTime.now();
        int updated = orderMapper.update(null, Wrappers.<ShopOrder>lambdaUpdate()
                .eq(ShopOrder::getId, order.getId())
                .eq(ShopOrder::getUserId, userId)
                .eq(ShopOrder::getStatus, OrderStatus.SHIPPED.name())
                .set(ShopOrder::getStatus, OrderStatus.COMPLETED.name())
                .set(ShopOrder::getCompletedAt, completedAt));
        if (updated != 1) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "订单状态已变化，请刷新后重试");
        }
        return toOrderDetail(getOwnedOrder(orderNo, userId));
    }

    @Override
    public PageResult<OrderSummaryVO> listAdminOrders(
            long page,
            long size,
            String status,
            String orderNo
    ) {
        LambdaQueryWrapper<ShopOrder> query = Wrappers.lambdaQuery();
        applyStatusFilter(query, status);
        if (StringUtils.hasText(orderNo)) {
            query.like(ShopOrder::getOrderNo, orderNo.trim());
        }
        return selectOrderPage(page, size, query);
    }

    @Override
    public OrderDetailVO getAdminOrder(String orderNo) {
        return toOrderDetail(getExistingOrder(orderNo));
    }

    @Override
    @Transactional
    public OrderDetailVO shipAdminOrder(String orderNo, OrderShipRequest request) {
        ShopOrder order = getExistingOrder(orderNo);
        if (OrderStatus.SHIPPED.name().equals(order.getStatus())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "订单已发货，请勿重复发货");
        }
        if (!OrderStatus.PAID.name().equals(order.getStatus())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "只有已支付订单可以发货");
        }

        LocalDateTime shippedAt = LocalDateTime.now();
        int updated = orderMapper.update(null, Wrappers.<ShopOrder>lambdaUpdate()
                .eq(ShopOrder::getId, order.getId())
                .eq(ShopOrder::getStatus, OrderStatus.PAID.name())
                .set(ShopOrder::getStatus, OrderStatus.SHIPPED.name())
                .set(ShopOrder::getShippingCompany, request.shippingCompany().trim())
                .set(ShopOrder::getTrackingNo, request.trackingNo().trim())
                .set(ShopOrder::getShippedAt, shippedAt));
        if (updated != 1) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "订单状态已变化，请刷新后重试");
        }
        return toOrderDetail(getExistingOrder(orderNo));
    }

    private PageResult<OrderSummaryVO> selectOrderPage(
            long page,
            long size,
            LambdaQueryWrapper<ShopOrder> query
    ) {
        query.orderByDesc(ShopOrder::getCreatedAt).orderByDesc(ShopOrder::getId);
        IPage<ShopOrder> result = orderMapper.selectPage(new Page<>(page, size), query);
        Map<String, List<OrderItem>> itemsByOrderNo = loadItemsByOrderNo(result.getRecords());
        Map<Long, String> usernames = loadUsernames(result.getRecords());
        List<OrderSummaryVO> records = result.getRecords().stream()
                .map(order -> toOrderSummary(
                        order,
                        usernames.get(order.getUserId()),
                        itemsByOrderNo.getOrDefault(order.getOrderNo(), List.of())
                ))
                .toList();

        return new PageResult<>(
                records,
                result.getTotal(),
                result.getCurrent(),
                result.getSize(),
                result.getPages()
        );
    }

    private Map<String, List<OrderItem>> loadItemsByOrderNo(List<ShopOrder> orders) {
        Set<String> orderNos = orders.stream()
                .map(ShopOrder::getOrderNo)
                .collect(Collectors.toSet());
        if (orderNos.isEmpty()) {
            return Collections.emptyMap();
        }
        return orderItemMapper.selectList(Wrappers.<OrderItem>lambdaQuery()
                        .in(OrderItem::getOrderNo, orderNos)
                        .orderByAsc(OrderItem::getId))
                .stream()
                .collect(Collectors.groupingBy(
                        OrderItem::getOrderNo,
                        LinkedHashMap::new,
                        Collectors.toList()
                ));
    }

    private Map<Long, String> loadUsernames(List<ShopOrder> orders) {
        Set<Long> userIds = orders.stream()
                .map(ShopOrder::getUserId)
                .collect(Collectors.toSet());
        if (userIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return userMapper.selectByIds(userIds).stream()
                .collect(Collectors.toMap(User::getId, User::getUsername));
    }

    private OrderSummaryVO toOrderSummary(
            ShopOrder order,
            String username,
            List<OrderItem> items
    ) {
        OrderItem firstItem = items.isEmpty() ? null : items.get(0);
        int totalQuantity = items.stream().mapToInt(OrderItem::getQuantity).sum();
        return new OrderSummaryVO(
                order.getOrderNo(),
                order.getUserId(),
                username,
                order.getStatus(),
                order.getTotalAmount(),
                order.getPayAmount(),
                order.getPaymentNo(),
                totalQuantity,
                items.size(),
                firstItem == null ? null : firstItem.getProductNameSnapshot(),
                firstItem == null ? null : firstItem.getProductImageSnapshot(),
                order.getCreatedAt()
        );
    }

    private OrderDetailVO toOrderDetail(ShopOrder order) {
        List<OrderItemVO> items = orderItemMapper.selectList(Wrappers.<OrderItem>lambdaQuery()
                        .eq(OrderItem::getOrderId, order.getId())
                        .orderByAsc(OrderItem::getId))
                .stream()
                .map(this::toOrderItemVO)
                .toList();
        Payment payment = paymentMapper.selectOne(Wrappers.<Payment>lambdaQuery()
                .eq(Payment::getPaymentNo, order.getPaymentNo()));
        User user = userMapper.selectById(order.getUserId());

        return new OrderDetailVO(
                order.getOrderNo(),
                order.getUserId(),
                user == null ? null : user.getUsername(),
                order.getStatus(),
                order.getTotalAmount(),
                order.getPayAmount(),
                order.getReceiverName(),
                order.getReceiverPhone(),
                order.getReceiverAddress(),
                order.getShippingCompany(),
                order.getTrackingNo(),
                order.getPaymentNo(),
                payment == null ? null : payment.getProvider(),
                payment == null ? null : payment.getStatus(),
                order.getPaidAt(),
                order.getShippedAt(),
                order.getCompletedAt(),
                order.getCancelledAt(),
                order.getCreatedAt(),
                items
        );
    }

    private OrderItemVO toOrderItemVO(OrderItem item) {
        return new OrderItemVO(
                item.getId(),
                item.getProductId(),
                item.getProductNameSnapshot(),
                item.getProductImageSnapshot(),
                item.getUnitPriceSnapshot(),
                item.getQuantity(),
                item.getSubtotal()
        );
    }

    private UserAddress getOwnedAddress(Long addressId, Long userId) {
        UserAddress address = addressMapper.selectOne(Wrappers.<UserAddress>lambdaQuery()
                .eq(UserAddress::getId, addressId)
                .eq(UserAddress::getUserId, userId));
        if (address == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "收货地址不存在");
        }
        return address;
    }

    private ShopOrder getOwnedOrder(String orderNo, Long userId) {
        ShopOrder order = orderMapper.selectOne(Wrappers.<ShopOrder>lambdaQuery()
                .eq(ShopOrder::getOrderNo, orderNo)
                .eq(ShopOrder::getUserId, userId));
        if (order == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "订单不存在");
        }
        return order;
    }

    private ShopOrder getExistingOrder(String orderNo) {
        ShopOrder order = orderMapper.selectOne(Wrappers.<ShopOrder>lambdaQuery()
                .eq(ShopOrder::getOrderNo, orderNo));
        if (order == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "订单不存在");
        }
        return order;
    }

    private LinkedHashMap<Long, Integer> mergeItems(List<OrderCreateItemRequest> items) {
        LinkedHashMap<Long, Integer> quantities = new LinkedHashMap<>();
        for (OrderCreateItemRequest item : items) {
            quantities.merge(item.productId(), item.quantity(), (current, added) -> {
                long merged = (long) current + added;
                if (merged > MAX_ITEM_QUANTITY) {
                    throw new BusinessException(HttpStatus.BAD_REQUEST, "单个商品数量不能超过 999");
                }
                return (int) merged;
            });
        }
        return quantities;
    }

    private PreparedOrderItem prepareItem(Long productId, int quantity, Product product) {
        if (product == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "商品不存在：" + productId);
        }
        if (!ProductStatus.ON_SALE.name().equals(product.getStatus())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "商品已下架：" + product.getName());
        }
        if (product.getStock() < quantity) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "商品库存不足：" + product.getName());
        }
        BigDecimal subtotal = product.getPrice().multiply(BigDecimal.valueOf(quantity));
        return new PreparedOrderItem(product, quantity, subtotal);
    }

    private String toAddressSnapshot(UserAddress address) {
        return address.getProvince()
                + address.getCity()
                + address.getDistrict()
                + " "
                + address.getDetailAddress();
    }

    private void applyStatusFilter(LambdaQueryWrapper<ShopOrder> query, String status) {
        if (StringUtils.hasText(status)) {
            query.eq(ShopOrder::getStatus, OrderStatus.parse(status).name());
        }
    }

    private record PreparedOrderItem(
            Product product,
            int quantity,
            BigDecimal subtotal
    ) {
    }
}
