package com.rideplatform.admin.dto;

import javax.validation.constraints.NotNull;

public record BindVehicleRequest(
        @NotNull(message = "请选择车辆")
        Long vehicleId
) {
}

