package com.rideplatform.admin.dto;

import javax.validation.constraints.DecimalMin;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.math.BigDecimal;

public record OpenCityRequest(
        @NotBlank(message = "请输入城市名称")
        String name,

        @NotBlank(message = "请输入城市行政区代码")
        String code,

        @NotNull(message = "请输入起步价")
        @DecimalMin(value = "0.01", message = "起步价必须大于 0")
        BigDecimal baseFare,

        @NotNull(message = "请输入包含里程")
        @DecimalMin(value = "0", message = "包含里程不能为负数")
        BigDecimal includedKm,

        @NotNull(message = "请输入每公里价格")
        @DecimalMin(value = "0.01", message = "每公里价格必须大于 0")
        BigDecimal pricePerKm,

        @NotNull(message = "请输入每分钟价格")
        @DecimalMin(value = "0", message = "每分钟价格不能为负数")
        BigDecimal pricePerMinute
) {
}

