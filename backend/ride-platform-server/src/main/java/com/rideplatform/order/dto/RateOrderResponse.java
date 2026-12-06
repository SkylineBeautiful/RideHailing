package com.rideplatform.order.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record RateOrderResponse(
        Long orderId,
        Integer rating,
        BigDecimal driverRating,
        BigDecimal driverServiceScore,
        LocalDateTime createdAt
) {
}
