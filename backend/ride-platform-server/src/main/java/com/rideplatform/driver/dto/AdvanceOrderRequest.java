package com.rideplatform.driver.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;

public record AdvanceOrderRequest(
        @NotBlank(message = "请选择下一步操作")
        @Pattern(
                regexp = "ARRIVE_PICKUP|START_TRIP|ARRIVE_DESTINATION|REQUEST_PAYMENT",
                message = "订单操作不合法"
        )
        String action
) {
}

