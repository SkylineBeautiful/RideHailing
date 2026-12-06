package com.rideplatform.payment.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PaymentResponse(
        Long orderId,
        String paymentNo,
        BigDecimal amount,
        String paymentMethod,
        String orderStatus,
        LocalDateTime paidAt
) {
}
