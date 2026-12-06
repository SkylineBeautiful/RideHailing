package com.rideplatform.admin.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

public record CancelOrderRequest(
        @NotBlank(message = "请填写取消原因")
        @Size(max = 300, message = "取消原因不能超过 300 个字符")
        String reason
) {
}

