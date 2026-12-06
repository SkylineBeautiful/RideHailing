package com.rideplatform.driver.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record DriverOrderResponse(
        Long id,
        String orderNo,
        String passengerName,
        String originName,
        BigDecimal originLatitude,
        BigDecimal originLongitude,
        String destinationName,
        BigDecimal destinationLatitude,
        BigDecimal destinationLongitude,
        BigDecimal distanceKm,
        int durationMinutes,
        BigDecimal totalFare,
        String status,
        LocalDateTime createdAt
) {
}

