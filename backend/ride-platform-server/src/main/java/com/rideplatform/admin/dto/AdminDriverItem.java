package com.rideplatform.admin.dto;

import java.math.BigDecimal;

public record AdminDriverItem(
        Long userId,
        String displayName,
        String maskedPhone,
        String cityName,
        String auditStatus,
        String workStatus,
        BigDecimal serviceScore,
        String vehiclePlate
) {
}

