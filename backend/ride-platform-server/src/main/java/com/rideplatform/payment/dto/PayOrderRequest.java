package com.rideplatform.payment.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;

public record PayOrderRequest(
        @NotBlank(message = "请选择支付方式")
        @Pattern(regexp = "SIMULATED", message = "当前仅支持模拟支付")
        String paymentMethod
) {
}

