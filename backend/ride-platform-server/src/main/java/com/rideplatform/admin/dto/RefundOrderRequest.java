package com.rideplatform.admin.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

public record RefundOrderRequest(
        @NotBlank(message = "请填写退款原因")
        @Size(max = 300, message = "退款原因不能超过 300 个字符")
        String reason
) {
}

