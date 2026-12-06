package com.rideplatform.driver.controller;

import com.rideplatform.common.api.ApiResponse;
import com.rideplatform.driver.dto.AdvanceOrderRequest;
import com.rideplatform.driver.dto.DriverOrderResponse;
import com.rideplatform.driver.dto.DriverCityRequest;
import com.rideplatform.driver.dto.DriverLocationRequest;
import com.rideplatform.driver.dto.DriverLocationResponse;
import com.rideplatform.driver.dto.DriverWorkspaceResponse;
import com.rideplatform.driver.dto.WorkStatusRequest;
import com.rideplatform.driver.service.DriverLocationService;
import com.rideplatform.driver.service.DriverService;
import com.rideplatform.map.dto.RideRouteResponse;
import com.rideplatform.user.security.AuthenticatedUser;
import com.rideplatform.user.security.JwtAuthInterceptor;
import com.rideplatform.order.dto.CityOption;
import com.rideplatform.order.service.RideRouteService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/driver")
public class DriverOrderController {

    private final DriverService driverService;
    private final DriverLocationService driverLocationService;
    private final RideRouteService rideRouteService;

    public DriverOrderController(
            DriverService driverService,
            DriverLocationService driverLocationService,
            RideRouteService rideRouteService
    ) {
        this.driverService = driverService;
        this.driverLocationService = driverLocationService;
        this.rideRouteService = rideRouteService;
    }

    @GetMapping("/workspace")
    public ApiResponse<DriverWorkspaceResponse> workspace(HttpServletRequest request) {
        return ApiResponse.success(driverService.workspace(principal(request)));
    }

    @GetMapping("/cities")
    public ApiResponse<List<CityOption>> cities() {
        return ApiResponse.success(driverService.listCities());
    }

    @PutMapping("/city")
    public ApiResponse<DriverWorkspaceResponse> setCity(
            @Valid @RequestBody DriverCityRequest body,
            HttpServletRequest request
    ) {
        return ApiResponse.success(driverService.setCity(principal(request), body.cityId()));
    }

    @PutMapping("/work-status")
    public ApiResponse<DriverWorkspaceResponse> setWorkStatus(
            @Valid @RequestBody WorkStatusRequest body,
            HttpServletRequest request
    ) {
        return ApiResponse.success(driverService.setWorkStatus(principal(request), body.workStatus()));
    }

    @PutMapping("/location")
    public ApiResponse<DriverLocationResponse> reportLocation(
            @Valid @RequestBody DriverLocationRequest body,
            HttpServletRequest request
    ) {
        return ApiResponse.success(driverLocationService.report(principal(request), body));
    }

    @GetMapping("/orders/{orderId}/route")
    public ApiResponse<RideRouteResponse> route(
            @PathVariable Long orderId,
            @RequestParam(defaultValue = "TRIP") String phase,
            HttpServletRequest request
    ) {
        return ApiResponse.success(rideRouteService.forDriver(orderId, phase, principal(request)));
    }

    @GetMapping("/orders/pending")
    public ApiResponse<List<DriverOrderResponse>> pendingOrders(HttpServletRequest request) {
        return ApiResponse.success(driverService.pendingOrders(principal(request)));
    }

    @PostMapping("/orders/{orderId}/accept")
    public ApiResponse<DriverOrderResponse> acceptOrder(
            @PathVariable Long orderId,
            HttpServletRequest request
    ) {
        return ApiResponse.success(driverService.acceptOrder(principal(request), orderId));
    }

    @GetMapping("/orders/current")
    public ApiResponse<DriverOrderResponse> currentOrder(HttpServletRequest request) {
        return ApiResponse.success(driverService.currentOrder(principal(request)));
    }

    @PutMapping("/orders/{orderId}/status")
    public ApiResponse<DriverOrderResponse> advanceOrder(
            @PathVariable Long orderId,
            @Valid @RequestBody AdvanceOrderRequest body,
            HttpServletRequest request
    ) {
        return ApiResponse.success(driverService.advanceOrder(principal(request), orderId, body.action()));
    }

    private AuthenticatedUser principal(HttpServletRequest request) {
        return (AuthenticatedUser) request.getAttribute(JwtAuthInterceptor.CURRENT_USER_ATTRIBUTE);
    }
}
