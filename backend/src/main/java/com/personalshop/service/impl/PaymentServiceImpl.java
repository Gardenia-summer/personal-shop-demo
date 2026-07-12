package com.personalshop.service.impl;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.personalshop.dto.MockPaymentRequest;
import com.personalshop.entity.Payment;
import com.personalshop.entity.ShopOrder;
import com.personalshop.enums.PaymentNotifyType;
import com.personalshop.exception.BusinessException;
import com.personalshop.mapper.PaymentMapper;
import com.personalshop.mapper.ShopOrderMapper;
import com.personalshop.service.PaymentService;
import com.personalshop.util.SecurityUtils;
import com.personalshop.vo.MockPaymentResultVO;
import com.personalshop.vo.PaymentVO;

@Service
public class PaymentServiceImpl implements PaymentService {

    private final MockPaymentProcessor mockPaymentProcessor;
    private final PaymentNotifyLogWriter notifyLogWriter;
    private final PaymentMapper paymentMapper;
    private final ShopOrderMapper orderMapper;

    public PaymentServiceImpl(
            MockPaymentProcessor mockPaymentProcessor,
            PaymentNotifyLogWriter notifyLogWriter,
            PaymentMapper paymentMapper,
            ShopOrderMapper orderMapper
    ) {
        this.mockPaymentProcessor = mockPaymentProcessor;
        this.notifyLogWriter = notifyLogWriter;
        this.paymentMapper = paymentMapper;
        this.orderMapper = orderMapper;
    }

    @Override
    public MockPaymentResultVO mockSuccess(MockPaymentRequest request) {
        return process(request, PaymentNotifyType.MOCK_SUCCESS, () ->
                mockPaymentProcessor.processSuccess(SecurityUtils.getCurrentUserId(), request));
    }

    @Override
    public MockPaymentResultVO mockFail(MockPaymentRequest request) {
        return process(request, PaymentNotifyType.MOCK_FAIL, () ->
                mockPaymentProcessor.processFail(SecurityUtils.getCurrentUserId(), request));
    }

    @Override
    public MockPaymentResultVO mockTimeout(MockPaymentRequest request) {
        return process(request, PaymentNotifyType.MOCK_TIMEOUT, () ->
                mockPaymentProcessor.processTimeout(SecurityUtils.getCurrentUserId(), request));
    }

    @Override
    public PaymentVO getCurrentUserPayment(String paymentNo) {
        Long userId = SecurityUtils.getCurrentUserId();
        Payment payment = paymentMapper.selectOne(Wrappers.<Payment>lambdaQuery()
                .eq(Payment::getPaymentNo, paymentNo)
                .eq(Payment::getUserId, userId));
        if (payment == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "支付记录不存在");
        }
        ShopOrder order = orderMapper.selectOne(Wrappers.<ShopOrder>lambdaQuery()
                .eq(ShopOrder::getOrderNo, payment.getOrderNo())
                .eq(ShopOrder::getUserId, userId));
        if (order == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "关联订单不存在");
        }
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

    private MockPaymentResultVO process(
            MockPaymentRequest request,
            PaymentNotifyType notifyType,
            PaymentAction action
    ) {
        try {
            return action.execute();
        } catch (BusinessException exception) {
            notifyLogWriter.recordFailure(notifyType, request, exception.getMessage());
            throw exception;
        }
    }

    @FunctionalInterface
    private interface PaymentAction {
        MockPaymentResultVO execute();
    }
}
