package com.rideplatform.order.dto;

import com.rideplatform.map.dto.MapPoint;
import java.math.BigDecimal;
import java.util.List;

public record QuoteResponse(
        Long cityId,
        String cityName,
        BigDecimal distanceKm,
        int durationMinutes,
        BigDecimal baseFare,
        BigDecimal distanceFare,
        BigDecimal timeFare,
        BigDecimal totalFare,
        String routeProvider,
        List<MapPoint> polyline
) {
}

