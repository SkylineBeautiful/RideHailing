package com.rideplatform.safety.controller;

import com.rideplatform.common.api.ApiResponse;
import com.rideplatform.safety.dto.ShareTripResponse;
import com.rideplatform.safety.service.SafetyService;
import com.rideplatform.user.security.AuthenticatedUser;
import com.rideplatform.user.security.JwtAuthInterceptor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;

@RestController
@RequestMapping("/api/passenger")
public class PassengerSafetyController {

    private final SafetyService safetyService;

    public PassengerSafetyController(SafetyService safetyService) {
        this.safetyService = safetyService;
    }

    @PostMapping("/orders/{orderId}/share")
    public ApiResponse<ShareTripResponse> share(
            @PathVariable Long orderId,
            HttpServletRequest request
    ) {
        AuthenticatedUser passenger = (AuthenticatedUser) request.getAttribute(
                JwtAuthInterceptor.CURRENT_USER_ATTRIBUTE);
        return ApiResponse.success(safetyService.createOrGetShare(orderId, passenger));
    }
}

