package com.rideplatform.admin.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record AdminPaymentInfo(
        String paymentNo,
        BigDecimal amount,
        String paymentMethod,
        String status,
        LocalDateTime paidAt
) {
}

