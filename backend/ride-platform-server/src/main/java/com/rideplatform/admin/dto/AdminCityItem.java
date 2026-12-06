package com.rideplatform.admin.dto;

import java.math.BigDecimal;

public record AdminCityItem(
        Long id,
        String code,
        String name,
        String status,
        long driverCount,
        BigDecimal baseFare,
        BigDecimal includedKm,
        BigDecimal pricePerKm,
        BigDecimal pricePerMinute
) {
}

