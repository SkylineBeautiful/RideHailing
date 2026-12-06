package com.rideplatform.driver.dto;

import javax.validation.constraints.NotNull;

public record DriverCityRequest(
        @NotNull(message = "请选择运营城市")
        Long cityId
) {
}

