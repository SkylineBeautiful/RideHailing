package com.rideplatform.order.dto;

import java.math.BigDecimal;

public record LocationOption(
        Long id,
        String name,
        String address,
        BigDecimal latitude,
        BigDecimal longitude
) {
}

