package com.rideplatform.safety.controller;

import com.rideplatform.common.api.ApiResponse;
import com.rideplatform.safety.dto.ReportSafetyEventRequest;
import com.rideplatform.safety.dto.SafetyEventResponse;
import com.rideplatform.safety.service.SafetyService;
import com.rideplatform.user.security.AuthenticatedUser;
import com.rideplatform.user.security.JwtAuthInterceptor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;

@RestController
@RequestMapping("/api/driver")
public class DriverSafetyController {

    private final SafetyService safetyService;

    public DriverSafetyController(SafetyService safetyService) {
        this.safetyService = safetyService;
    }

    @PostMapping("/orders/{orderId}/safety-events")
    public ApiResponse<SafetyEventResponse> report(
            @PathVariable Long orderId,
            @Valid @RequestBody ReportSafetyEventRequest body,
            HttpServletRequest request
    ) {
        AuthenticatedUser driver = (AuthenticatedUser) request.getAttribute(
                JwtAuthInterceptor.CURRENT_USER_ATTRIBUTE);
        return ApiResponse.success(safetyService.report(orderId, driver, body));
    }
}

