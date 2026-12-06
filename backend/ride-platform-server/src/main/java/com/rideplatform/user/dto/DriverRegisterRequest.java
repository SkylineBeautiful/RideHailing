package com.rideplatform.user.dto;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;

public record DriverRegisterRequest(
        @NotBlank(message = "请输入姓名")
        @Size(max = 30, message = "姓名过长")
        String displayName,

        @NotBlank(message = "请输入手机号")
        @Pattern(regexp = "^1\\d{10}$", message = "请输入 11 位手机号")
        String phone,

        @NotBlank(message = "请输入密码")
        @Size(min = 6, max = 30, message = "密码长度应为 6 至 30 位")
        String password,

        @NotNull(message = "请选择运营城市")
        Long cityId,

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

