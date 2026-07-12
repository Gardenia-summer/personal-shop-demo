package com.personalshop.controller;

import java.util.List;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.personalshop.common.ApiResponse;
import com.personalshop.dto.AddressRequest;
import com.personalshop.service.AddressService;
import com.personalshop.vo.AddressVO;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;

@Validated
@RestController
@RequestMapping("/api/addresses")
public class AddressController {

    private final AddressService addressService;

    public AddressController(AddressService addressService) {
        this.addressService = addressService;
    }

    @GetMapping
    public ApiResponse<List<AddressVO>> list() {
        return ApiResponse.success(addressService.listCurrentUserAddresses());
    }

    @PostMapping
    public ApiResponse<AddressVO> create(@Valid @RequestBody AddressRequest request) {
        return ApiResponse.success("收货地址已新增", addressService.createAddress(request));
    }

    @PutMapping("/{id}")
    public ApiResponse<AddressVO> update(
            @PathVariable @Positive(message = "地址 ID 必须大于 0") Long id,
            @Valid @RequestBody AddressRequest request
    ) {
        return ApiResponse.success("收货地址已更新", addressService.updateAddress(id, request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(
            @PathVariable @Positive(message = "地址 ID 必须大于 0") Long id
    ) {
        addressService.deleteAddress(id);
        return ApiResponse.success("收货地址已删除", null);
    }

    @PutMapping("/{id}/default")
    public ApiResponse<AddressVO> setDefault(
            @PathVariable @Positive(message = "地址 ID 必须大于 0") Long id
    ) {
        return ApiResponse.success("默认地址已设置", addressService.setDefaultAddress(id));
    }
}
