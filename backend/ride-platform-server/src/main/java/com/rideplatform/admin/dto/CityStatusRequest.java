package com.rideplatform.admin.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;

public record CityStatusRequest(
        @NotBlank(message = "请选择城市状态")
        @Pattern(regexp = "ACTIVE|INACTIVE", message = "城市状态不合法")
        String status
) {
}

