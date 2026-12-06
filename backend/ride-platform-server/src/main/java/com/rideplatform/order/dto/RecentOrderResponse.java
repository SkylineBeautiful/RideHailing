package com.rideplatform.order.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record RecentOrderResponse(
        Long id,
        String orderNo,
        String originName,
        String destinationName,
        BigDecimal totalFare,
        String status,
        LocalDateTime createdAt,
        boolean rated
) {
}

