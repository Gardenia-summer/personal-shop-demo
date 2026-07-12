package com.personalshop.service;

import com.personalshop.dto.MockPaymentRequest;
import com.personalshop.vo.MockPaymentResultVO;
import com.personalshop.vo.PaymentVO;

public interface PaymentService {

    MockPaymentResultVO mockSuccess(MockPaymentRequest request);

    MockPaymentResultVO mockFail(MockPaymentRequest request);

    MockPaymentResultVO mockTimeout(MockPaymentRequest request);

    PaymentVO getCurrentUserPayment(String paymentNo);
}
