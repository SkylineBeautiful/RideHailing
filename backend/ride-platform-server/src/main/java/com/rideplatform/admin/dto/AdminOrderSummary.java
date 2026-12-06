package com.rideplatform.admin.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record AdminOrderSummary(
        Long id,
        String orderNo,
        String passengerName,
        String driverName,
        String driverPlate,
        String originName,
        String destinationName,
        BigDecimal distanceKm,
        BigDecimal totalFare,
        String status,
        LocalDateTime createdAt
) {
}

