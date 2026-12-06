package com.rideplatform.user.dto;

public record DriverRegisterResponse(
        Long userId,
        String displayName,
        String cityName,
        String auditStatus,
        String message
) {
}

