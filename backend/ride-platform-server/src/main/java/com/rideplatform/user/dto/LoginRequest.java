package com.rideplatform.user.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;

public record LoginRequest(
        @NotBlank(message = "请输入手机号")
        @Pattern(regexp = "^1\\d{10}$", message = "请输入 11 位手机号")
        String phone,

        @NotBlank(message = "请输入密码")
        String password
) {
}

