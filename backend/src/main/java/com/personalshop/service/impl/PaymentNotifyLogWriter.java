package com.personalshop.service.impl;

import java.time.LocalDateTime;
import java.util.Map;

import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.personalshop.dto.MockPaymentRequest;
import com.personalshop.entity.Payment;
import com.personalshop.entity.PaymentNotifyLog;
import com.personalshop.enums.NotifyProcessStatus;
import com.personalshop.enums.PaymentNotifyType;
import com.personalshop.enums.PaymentProvider;
import com.personalshop.mapper.PaymentMapper;
import com.personalshop.mapper.PaymentNotifyLogMapper;

@Service
public class PaymentNotifyLogWriter {

    private static final int MAX_MESSAGE_LENGTH = 255;

    private final PaymentNotifyLogMapper notifyLogMapper;
    private final PaymentMapper paymentMapper;
    private final ObjectMapper objectMapper;

    public PaymentNotifyLogWriter(
            PaymentNotifyLogMapper notifyLogMapper,
            PaymentMapper paymentMapper,
            ObjectMapper objectMapper
    ) {
        this.notifyLogMapper = notifyLogMapper;
        this.paymentMapper = paymentMapper;
        this.objectMapper = objectMapper;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void recordSuccess(
            Payment payment,
            PaymentNotifyType notifyType,
            MockPaymentRequest request,
            String message
    ) {
        insertLog(
                payment.getPaymentNo(),
                payment.getOrderNo(),
                notifyType,
                request,
                NotifyProcessStatus.SUCCESS,
                message
        );
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordFailure(
            PaymentNotifyType notifyType,
            MockPaymentRequest request,
            String message
    ) {
        Payment payment = paymentMapper.selectOne(Wrappers.<Payment>lambdaQuery()
                .eq(Payment::getPaymentNo, request.paymentNo()));
        insertLog(
                request.paymentNo(),
                payment == null ? "UNKNOWN" : payment.getOrderNo(),
                notifyType,
                request,
                NotifyProcessStatus.FAILED,
                message
        );
    }

    private void insertLog(
            String paymentNo,
            String orderNo,
            PaymentNotifyType notifyType,
            MockPaymentRequest request,
            NotifyProcessStatus processStatus,
            String message
    ) {
        PaymentNotifyLog log = new PaymentNotifyLog();
        log.setPaymentNo(paymentNo);
        log.setOrderNo(orderNo);
        log.setProvider(PaymentProvider.MOCK.name());
        log.setNotifyType(notifyType.name());
        log.setNotifyPayload(toPayload(notifyType, request));
        log.setProcessStatus(processStatus.name());
        log.setProcessMessage(truncate(message));
        log.setDeleted(0);
        notifyLogMapper.insert(log);
    }

    private String toPayload(PaymentNotifyType notifyType, MockPaymentRequest request) {
        try {
            return objectMapper.writeValueAsString(Map.of(
                    "notifyType", notifyType.name(),
                    "paymentNo", request.paymentNo(),
                    "amount", request.amount(),
                    "receivedAt", LocalDateTime.now().toString()
            ));
        } catch (JsonProcessingException exception) {
            return "{}";
        }
    }

    private String truncate(String message) {
        if (message == null || message.length() <= MAX_MESSAGE_LENGTH) {
            return message;
        }
        return message.substring(0, MAX_MESSAGE_LENGTH);
    }
}
