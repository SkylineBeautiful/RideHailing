package com.rideplatform.driver.dto;

import java.math.BigDecimal;

public record DriverWorkspaceResponse(
        Long cityId,
        String displayName,
        String cityName,
        String vehiclePlate,
        String vehicleModel,
        String auditStatus,
        String workStatus,
        BigDecimal serviceScore,
        BigDecimal rating,
        BigDecimal currentLatitude,
        BigDecimal currentLongitude
) {
}

