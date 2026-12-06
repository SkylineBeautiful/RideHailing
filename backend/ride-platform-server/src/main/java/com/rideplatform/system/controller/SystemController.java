package com.rideplatform.system.controller;

import com.rideplatform.common.api.ApiResponse;
import com.rideplatform.system.dto.HealthResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@RestController
@RequestMapping("/api/system")
public class SystemController {

    @GetMapping("/health")
    public ApiResponse<HealthResponse> health() {
        HealthResponse health = new HealthResponse(
                "UP",
                "ride-platform-server",
                "0.1.0",
                Instant.now(),
                "部署与交付收尾"
        );
        return ApiResponse.success(health);
    }
}

