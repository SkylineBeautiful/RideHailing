package com.rideplatform.order.dto;

import javax.validation.constraints.DecimalMax;
import javax.validation.constraints.DecimalMin;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.math.BigDecimal;

public record PlaceRequest(
        @NotBlank(message = "地点名称不能为空")
        String name,

        @NotNull(message = "纬度不能为空")
        @DecimalMin(value = "-90", message = "纬度不合法")
        @DecimalMax(value = "90", message = "纬度不合法")
        BigDecimal latitude,

        @NotNull(message = "经度不能为空")
        @DecimalMin(value = "-180", message = "经度不合法")
        @DecimalMax(value = "180", message = "经度不合法")
        BigDecimal longitude
) {
}

