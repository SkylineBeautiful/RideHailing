package com.rideplatform.admin.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;

public record AuditDriverRequest(
        @NotBlank(message = "请选择审核结果")
        @Pattern(regexp = "APPROVED|REJECTED", message = "审核结果不合法")
        String auditStatus,

        @NotBlank(message = "请填写审核原因")
        @Size(max = 300, message = "审核原因不能超过 300 个字符")
        String reason
) {
}

