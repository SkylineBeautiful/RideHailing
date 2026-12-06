package com.rideplatform.order.dto;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;

public record QuoteRequest(
        @NotNull(message = "请选择服务城市")
        Long cityId,

        @Valid
        @NotNull(message = "请选择起点")
        PlaceRequest origin,

        @Valid
        @NotNull(message = "请选择终点")
        PlaceRequest destination
) {
}

