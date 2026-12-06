package com.rideplatform.admin.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record AdminRefundInfo(
        String refundNo,
        BigDecimal amount,
        String reason,
        String status,
        LocalDateTime refundedAt
) {
}

