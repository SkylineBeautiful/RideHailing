package com.rideplatform.admin.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record RefundOrderResponse(
        Long orderId,
        String refundNo,
        BigDecimal amount,
        String orderStatus,
        String reason,
        LocalDateTime refundedAt
) {
}
