package com.rideplatform.safety.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;

public record ResolveSafetyEventRequest(
        @NotBlank(message = "请选择处理结果")
        @Pattern(regexp = "RESOLVED", message = "处理状态不合法")
        String status,

        @NotBlank(message = "请填写处理说明")
        @Size(max = 300, message = "处理说明不能超过 300 个字符")
        String resolution
) {
}

