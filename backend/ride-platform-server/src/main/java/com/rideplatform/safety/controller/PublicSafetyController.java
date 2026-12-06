package com.rideplatform.safety.controller;

import com.rideplatform.common.api.ApiResponse;
import com.rideplatform.safety.dto.SharedTripResponse;
import com.rideplatform.safety.service.SafetyService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/public")
public class PublicSafetyController {

    private final SafetyService safetyService;

    public PublicSafetyController(SafetyService safetyService) {
        this.safetyService = safetyService;
    }

    @GetMapping("/trips/{shareCode}")
    public ApiResponse<SharedTripResponse> trip(@PathVariable String shareCode) {
        return ApiResponse.success(safetyService.publicTrip(shareCode));
    }
}

