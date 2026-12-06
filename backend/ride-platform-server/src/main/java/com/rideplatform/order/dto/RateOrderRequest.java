package com.rideplatform.order.dto;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

public record RateOrderRequest(
        @NotNull(message = "请选择评分")
        @Min(value = 1, message = "评分最低为 1 分")
        @Max(value = 5, message = "评分最高为 5 分")
        Integer rating,

        @Size(max = 300, message = "评价不能超过 300 个字符")
        String comment
) {
}
