package com.rideplatform.order.dto;

import javax.validation.constraints.DecimalMax;
import javax.validation.constraints.DecimalMin;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.math.BigDecimal;

public record SavedPlaceRequest(
        @NotBlank(message = "请选择地点标签")
        @Size(max = 20, message = "地点标签不能超过 20 个字符")
        String label,

        @NotBlank(message = "地点名称不能为空")
        @Size(max = 80, message = "地点名称不能超过 80 个字符")
        String name,

        @Size(max = 160, message = "详细地址不能超过 160 个字符")
        String address,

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
