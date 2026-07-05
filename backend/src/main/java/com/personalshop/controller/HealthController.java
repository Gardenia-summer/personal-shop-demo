package com.personalshop.controller;

import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.personalshop.common.ApiResponse;

@RestController
@RequestMapping("/api")
public class HealthController {

    private final Environment environment;

    @Value("${spring.application.name}")
    private String applicationName;

    public HealthController(Environment environment) {
        this.environment = environment;
    }

    @GetMapping("/health")
    public ApiResponse<Map<String, String>> health() {
        String[] profiles = environment.getActiveProfiles();
        String profile = profiles.length == 0 ? "default" : String.join(",", profiles);

        return ApiResponse.success(Map.of(
                "status", "UP",
                "application", applicationName,
                "profile", profile
        ));
    }
}
