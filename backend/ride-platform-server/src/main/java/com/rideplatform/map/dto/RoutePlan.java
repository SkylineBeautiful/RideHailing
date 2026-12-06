package com.rideplatform.map.dto;

import java.math.BigDecimal;
import java.util.List;

public record RoutePlan(
        BigDecimal distanceKm,
        int durationMinutes,
        String provider,
        List<MapPoint> polyline
) {
}

