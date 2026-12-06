package com.rideplatform.driver.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;

public record WorkStatusRequest(
        @NotBlank(message = "请选择接单状态")
        @Pattern(regexp = "ONLINE|OFFLINE", message = "接单状态只能是 ONLINE 或 OFFLINE")
        String workStatus
) {
}

