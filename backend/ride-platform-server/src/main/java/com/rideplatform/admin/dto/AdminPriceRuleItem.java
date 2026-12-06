package com.rideplatform.admin.dto;

import java.math.BigDecimal;

public record AdminPriceRuleItem(
        Long id,
        Long cityId,
        String cityName,
        BigDecimal baseFare,
        BigDecimal includedKm,
        BigDecimal pricePerKm,
        BigDecimal pricePerMinute
) {
}

