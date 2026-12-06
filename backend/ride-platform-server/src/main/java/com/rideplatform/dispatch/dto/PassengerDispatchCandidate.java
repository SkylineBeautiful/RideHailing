package com.rideplatform.dispatch.dto;

import java.math.BigDecimal;
import java.util.List;

public record PassengerDispatchCandidate(
        int rank,
        Long driverUserId,
        String driverName,
        String vehiclePlate,
        int etaMinutes,
        int currentLoad,
        BigDecimal etaScore,
        BigDecimal loadScore,
        BigDecimal serviceScore,
        BigDecimal vehicleMatchScore,
        BigDecimal totalScore,
        boolean available,
        boolean recommended,
        boolean selected,
        List<String> reasons,
        String conclusion
) {
}
