package com.rideplatform.admin.dto;

import java.math.BigDecimal;

public record AdminDispatchCandidate(
        String driverName,
        String vehiclePlate,
        int etaMinutes,
        int currentLoad,
        BigDecimal serviceScore,
        BigDecimal vehicleMatchScore,
        BigDecimal totalScore,
        boolean available,
        boolean recommended,
        boolean selected
) {
}

