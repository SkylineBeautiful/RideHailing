package com.rideplatform.map.dto;

import java.math.BigDecimal;

public record PlaceOption(
        String id,
        String name,
        String address,
        BigDecimal latitude,
        BigDecimal longitude,
        Integer distanceMeters,
        String type,
        String recommendationReason
) {
}

