package com.rideplatform.safety.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;

public record ReportSafetyEventRequest(
        @NotBlank(message = "请选择安全事件类型")
        @Pattern(regexp = "LONG_STOP|ROUTE_DEVIATION|DRIVER_UNREACHABLE", message = "安全事件类型不合法")
        String eventType,

        @NotBlank(message = "请填写安全事件说明")
        @Size(max = 300, message = "安全事件说明不能超过 300 个字符")
        String description
) {
}

