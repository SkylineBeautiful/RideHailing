package com.rideplatform.safety.dto;

import java.time.LocalDateTime;

public record SharedTripResponse(
        String orderNo,
        String originName,
        String destinationName,
        String status,
        String driverName,
        String vehiclePlate,
        LocalDateTime expiresAt
) {
}

