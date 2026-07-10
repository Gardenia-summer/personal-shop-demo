package com.personalshop.controller;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.personalshop.common.ApiResponse;
import com.personalshop.security.UserPrincipal;
import com.personalshop.util.SecurityUtils;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    @GetMapping("/health")
    public ApiResponse<Map<String, Object>> health() {
        UserPrincipal currentUser = SecurityUtils.getCurrentUser();
        return ApiResponse.success(Map.of(
                "status", "UP",
                "userId", currentUser.getId(),
                "username", currentUser.getUsername(),
                "role", currentUser.getRole()
        ));
    }
}
