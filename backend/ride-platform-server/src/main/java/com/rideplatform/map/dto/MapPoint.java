package com.rideplatform.map.dto;

import java.math.BigDecimal;

public record MapPoint(
        BigDecimal longitude,
        BigDecimal latitude
) {
}

