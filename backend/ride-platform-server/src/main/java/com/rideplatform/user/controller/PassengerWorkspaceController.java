package com.rideplatform.user.controller;

import com.rideplatform.common.api.ApiResponse;
import com.rideplatform.user.dto.WorkspaceResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/passenger")
public class PassengerWorkspaceController {

    @GetMapping("/workspace")
    public ApiResponse<WorkspaceResponse> workspace() {
        return ApiResponse.success(new WorkspaceResponse("PASSENGER", "乘客权限验证通过，可以开始创建行程"));
    }
}

