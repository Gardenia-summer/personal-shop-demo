package com.personalshop.controller;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.personalshop.common.ApiResponse;
import com.personalshop.dto.MockPaymentRequest;
import com.personalshop.service.PaymentService;
import com.personalshop.vo.MockPaymentResultVO;
import com.personalshop.vo.PaymentVO;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Validated
@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/mock/success")
    public ApiResponse<MockPaymentResultVO> mockSuccess(
            @Valid @RequestBody MockPaymentRequest request
    ) {
        MockPaymentResultVO result = paymentService.mockSuccess(request);
        return ApiResponse.success(result.resultMessage(), result);
    }

    @PostMapping("/mock/fail")
    public ApiResponse<MockPaymentResultVO> mockFail(
            @Valid @RequestBody MockPaymentRequest request
    ) {
        MockPaymentResultVO result = paymentService.mockFail(request);
        return ApiResponse.success(result.resultMessage(), result);
    }

    @PostMapping("/mock/timeout")
    public ApiResponse<MockPaymentResultVO> mockTimeout(
            @Valid @RequestBody MockPaymentRequest request
    ) {
        MockPaymentResultVO result = paymentService.mockTimeout(request);
        return ApiResponse.success(result.resultMessage(), result);
    }

    @GetMapping("/{paymentNo}")
    public ApiResponse<PaymentVO> detail(
            @PathVariable
            @NotBlank(message = "支付单号不能为空")
            @Size(max = 64, message = "支付单号不能超过 64 个字符") String paymentNo
    ) {
        return ApiResponse.success(paymentService.getCurrentUserPayment(paymentNo));
    }
}
