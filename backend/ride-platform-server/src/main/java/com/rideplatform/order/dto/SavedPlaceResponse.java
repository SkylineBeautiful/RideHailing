package com.rideplatform.order.dto;

import java.math.BigDecimal;

public record SavedPlaceResponse(
        Long id,
        String label,
        String name,
        String address,
        BigDecimal latitude,
        BigDecimal longitude
) {
}
