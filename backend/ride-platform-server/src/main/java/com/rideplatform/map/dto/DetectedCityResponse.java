package com.rideplatform.map.dto;

import com.rideplatform.order.dto.CityOption;

public record DetectedCityResponse(
        String detectedCityName,
        CityOption city,
        boolean serviceable,
        String message
) {
}

