package com.rideplatform.driver.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PassengerDriverLocationResponse(
        Long driverUserId,
        String driverName,
        String vehiclePlate,
        BigDecimal latitude,
        BigDecimal longitude,
        String orderStatus,
        LocalDateTime updatedAt
) {
}
