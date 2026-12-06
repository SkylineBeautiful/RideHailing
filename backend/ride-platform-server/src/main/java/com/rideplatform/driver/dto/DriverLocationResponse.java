package com.rideplatform.driver.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record DriverLocationResponse(
        BigDecimal latitude,
        BigDecimal longitude,
        LocalDateTime updatedAt
) {
}
