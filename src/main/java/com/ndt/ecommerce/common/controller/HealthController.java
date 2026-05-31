package com.ndt.ecommerce.common.controller;

import com.ndt.ecommerce.common.response.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/health")
public class HealthController {

    @GetMapping
    public ApiResponse<Map<String, String>> healthCheck() {
        Map<String, String> data = new HashMap<>();
        data.put("status", "UP");
        return ApiResponse.success("E-commerce Backend API is running", data);
    }
}
