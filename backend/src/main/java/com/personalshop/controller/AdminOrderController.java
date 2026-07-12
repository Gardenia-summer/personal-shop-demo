package com.personalshop.controller;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.personalshop.common.ApiResponse;
import com.personalshop.common.PageResult;
import com.personalshop.dto.OrderShipRequest;
import com.personalshop.service.OrderService;
import com.personalshop.vo.OrderDetailVO;
import com.personalshop.vo.OrderSummaryVO;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.Valid;

@Validated
@RestController
@RequestMapping("/api/admin/orders")
public class AdminOrderController {

    private final OrderService orderService;

    public AdminOrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping
    public ApiResponse<PageResult<OrderSummaryVO>> list(
            @RequestParam(defaultValue = "1")
            @Min(value = 1, message = "页码必须大于 0") long page,
            @RequestParam(defaultValue = "10")
            @Min(value = 1, message = "每页数量必须大于 0")
            @Max(value = 100, message = "每页数量不能超过 100") long size,
            @RequestParam(required = false)
            @Size(max = 30, message = "订单状态不能超过 30 个字符") String status,
            @RequestParam(required = false)
            @Size(max = 64, message = "订单号搜索不能超过 64 个字符") String orderNo
    ) {
        return ApiResponse.success(orderService.listAdminOrders(page, size, status, orderNo));
    }

    @GetMapping("/{orderNo}")
    public ApiResponse<OrderDetailVO> detail(
            @PathVariable
            @NotBlank(message = "订单号不能为空")
            @Size(max = 64, message = "订单号不能超过 64 个字符") String orderNo
    ) {
        return ApiResponse.success(orderService.getAdminOrder(orderNo));
    }

    @PutMapping("/{orderNo}/ship")
    public ApiResponse<OrderDetailVO> ship(
            @PathVariable
            @NotBlank(message = "订单号不能为空")
            @Size(max = 64, message = "订单号不能超过 64 个字符") String orderNo,
            @Valid @RequestBody OrderShipRequest request
    ) {
        return ApiResponse.success("订单发货成功", orderService.shipAdminOrder(orderNo, request));
    }
}
