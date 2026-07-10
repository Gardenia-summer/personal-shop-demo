package com.personalshop.vo;

public record LoginVO(
        String token,
        String tokenType,
        long expiresIn,
        UserInfoVO user
) {
}
