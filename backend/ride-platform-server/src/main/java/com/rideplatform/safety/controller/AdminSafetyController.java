package com.rideplatform.safety.controller;

import com.rideplatform.common.api.ApiResponse;
import com.rideplatform.safety.dto.ResolveSafetyEventRequest;
import com.rideplatform.safety.dto.SafetyEventResponse;
import com.rideplatform.safety.service.SafetyService;
import com.rideplatform.user.security.AuthenticatedUser;
import com.rideplatform.user.security.JwtAuthInterceptor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;

@RestController
@RequestMapping("/api/admin")
public class AdminSafetyController {

    private final SafetyService safetyService;

    public AdminSafetyController(SafetyService safetyService) {
        this.safetyService = safetyService;
    }

    @PutMapping("/safety-events/{eventId}/resolve")
    public ApiResponse<SafetyEventResponse> resolve(
            @PathVariable Long eventId,
            @Valid @RequestBody ResolveSafetyEventRequest body,
            HttpServletRequest request
    ) {
        AuthenticatedUser admin = (AuthenticatedUser) request.getAttribute(
                JwtAuthInterceptor.CURRENT_USER_ATTRIBUTE);
        return ApiResponse.success(safetyService.resolve(eventId, admin, body));
    }
}
