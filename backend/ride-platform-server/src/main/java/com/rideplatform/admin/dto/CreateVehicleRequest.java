package com.rideplatform.admin.dto;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

public record CreateVehicleRequest(
        @NotBlank(message = "请输入车牌号")
        @Size(max = 20, message = "车牌号过长")
        String plateNo,

        @NotBlank(message = "请输入车型")
        String model,

        @NotBlank(message = "请输入车辆颜色")
        String color,

        @Min(value = 2, message = "座位数不能少于 2")
        @Max(value = 8, message = "座位数不能超过 8")
        int seats
) {
}

