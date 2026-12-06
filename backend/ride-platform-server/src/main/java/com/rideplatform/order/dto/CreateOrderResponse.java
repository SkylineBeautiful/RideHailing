package com.rideplatform.order.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record CreateOrderResponse(
        Long id,
        String orderNo,
        String status,
        BigDecimal totalFare,
        LocalDateTime createdAt
) {
}

