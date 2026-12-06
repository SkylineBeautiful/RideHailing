package com.rideplatform.admin.controller;

import com.rideplatform.admin.dto.AdminOrderDetail;
import com.rideplatform.admin.dto.AdminOrderSummary;
import com.rideplatform.admin.dto.AdminOverviewResponse;
import com.rideplatform.admin.dto.RefundOrderRequest;
import com.rideplatform.admin.dto.RefundOrderResponse;
import com.rideplatform.admin.service.AdminOrderService;
import com.rideplatform.common.api.ApiResponse;
import com.rideplatform.user.security.AuthenticatedUser;
import com.rideplatform.user.security.JwtAuthInterceptor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/admin")
public class AdminOrderController {

    private final AdminOrderService adminOrderService;

    public AdminOrderController(AdminOrderService adminOrderService) {
        this.adminOrderService = adminOrderService;
    }

    @GetMapping("/overview")
    public ApiResponse<AdminOverviewResponse> overview() {
        return ApiResponse.success(adminOrderService.overview());
    }

    @GetMapping("/orders")
    public ApiResponse<List<AdminOrderSummary>> orders(
            @RequestParam(required = false) String status
    ) {
        return ApiResponse.success(adminOrderService.listOrders(status));
    }

    @GetMapping(value = "/orders/export", produces = "text/csv")
    public ResponseEntity<byte[]> exportOrders() {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=ride-orders.csv")
                .contentType(new MediaType("text", "csv", java.nio.charset.StandardCharsets.UTF_8))
                .body(adminOrderService.exportOrdersCsv());
    }

    @GetMapping("/orders/{orderId}")
    public ApiResponse<AdminOrderDetail> detail(@PathVariable Long orderId) {
        return ApiResponse.success(adminOrderService.detail(orderId));
    }

    @PostMapping("/orders/{orderId}/refund")
    public ApiResponse<RefundOrderResponse> refund(
            @PathVariable Long orderId,
            @Valid @RequestBody RefundOrderRequest body,
            HttpServletRequest request
    ) {
        AuthenticatedUser admin = (AuthenticatedUser) request.getAttribute(
                JwtAuthInterceptor.CURRENT_USER_ATTRIBUTE);
        return ApiResponse.success(adminOrderService.refund(orderId, body, admin));
    }
}
