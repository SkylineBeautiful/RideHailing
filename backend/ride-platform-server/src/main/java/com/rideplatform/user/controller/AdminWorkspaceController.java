package com.rideplatform.user.controller;

import com.rideplatform.common.api.ApiResponse;
import com.rideplatform.user.dto.WorkspaceResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
public class AdminWorkspaceController {

    @GetMapping("/workspace")
    public ApiResponse<WorkspaceResponse> workspace() {
        return ApiResponse.success(new WorkspaceResponse("ADMIN", "管理员权限验证通过，可以开始审核司机"));
    }
}

