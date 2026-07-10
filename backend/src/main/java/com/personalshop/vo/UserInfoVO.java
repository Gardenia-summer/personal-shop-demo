package com.personalshop.vo;

public record UserInfoVO(
        Long id,
        String username,
        String email,
        String phone,
        String role
) {
}
