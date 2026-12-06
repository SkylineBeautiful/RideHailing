package com.rideplatform.order.controller;

import com.rideplatform.common.api.ApiResponse;
import com.rideplatform.admin.dto.CancelOrderRequest;
import com.rideplatform.dispatch.dto.PassengerDispatchExplanationResponse;
import com.rideplatform.driver.dto.PassengerDriverLocationResponse;
import com.rideplatform.driver.service.DriverLocationService;
import com.rideplatform.map.dto.RideRouteResponse;
import com.rideplatform.order.dto.CityOption;
import com.rideplatform.order.dto.CreateOrderResponse;
import com.rideplatform.order.dto.LocationOption;
import com.rideplatform.order.dto.OrderTimelineResponse;
import com.rideplatform.order.dto.QuoteRequest;
import com.rideplatform.order.dto.QuoteResponse;
import com.rideplatform.order.dto.RateOrderRequest;
import com.rideplatform.order.dto.RateOrderResponse;
import com.rideplatform.order.dto.RecentOrderResponse;
import com.rideplatform.order.service.OrderService;
import com.rideplatform.order.service.RideRouteService;
import com.rideplatform.payment.dto.PayOrderRequest;
import com.rideplatform.payment.dto.PaymentResponse;
import com.rideplatform.user.security.AuthenticatedUser;
import com.rideplatform.user.security.JwtAuthInterceptor;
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
@RequestMapping("/api/passenger")
public class PassengerOrderController {

    private final OrderService orderService;
    private final DriverLocationService driverLocationService;
    private final RideRouteService rideRouteService;

    public PassengerOrderController(
            OrderService orderService,
            DriverLocationService driverLocationService,
            RideRouteService rideRouteService
    ) {
        this.orderService = orderService;
        this.driverLocationService = driverLocationService;
        this.rideRouteService = rideRouteService;
    }

    @GetMapping("/cities")
    public ApiResponse<List<CityOption>> cities(
            @RequestParam(required = false) String keywords
    ) {
        return ApiResponse.success(orderService.listCities(keywords));
    }

    @GetMapping("/locations")
    public ApiResponse<List<LocationOption>> locations(@RequestParam Long cityId) {
        return ApiResponse.success(orderService.listLocations(cityId));
    }

    @PostMapping("/orders/quote")
    public ApiResponse<QuoteResponse> quote(@Valid @RequestBody QuoteRequest request) {
        return ApiResponse.success(orderService.quote(request));
    }

    @PostMapping("/orders")
    public ApiResponse<CreateOrderResponse> createOrder(
            @Valid @RequestBody QuoteRequest request,
            HttpServletRequest httpRequest
    ) {
        AuthenticatedUser passenger = (AuthenticatedUser) httpRequest.getAttribute(
                JwtAuthInterceptor.CURRENT_USER_ATTRIBUTE);
        return ApiResponse.success(orderService.createOrder(request, passenger));
    }

    @GetMapping("/orders/recent")
    public ApiResponse<List<RecentOrderResponse>> recentOrders(HttpServletRequest request) {
        AuthenticatedUser passenger = (AuthenticatedUser) request.getAttribute(
                JwtAuthInterceptor.CURRENT_USER_ATTRIBUTE);
        return ApiResponse.success(orderService.listRecentOrders(passenger.id()));
    }

    @GetMapping("/orders/{orderId}/dispatch-explanation")
    public ApiResponse<PassengerDispatchExplanationResponse> dispatchExplanation(
            @PathVariable Long orderId,
            HttpServletRequest request
    ) {
        AuthenticatedUser passenger = (AuthenticatedUser) request.getAttribute(
                JwtAuthInterceptor.CURRENT_USER_ATTRIBUTE);
        return ApiResponse.success(orderService.dispatchExplanation(orderId, passenger));
    }

    @GetMapping("/orders/{orderId}/timeline")
    public ApiResponse<OrderTimelineResponse> timeline(
            @PathVariable Long orderId,
            HttpServletRequest request
    ) {
        AuthenticatedUser passenger = (AuthenticatedUser) request.getAttribute(
                JwtAuthInterceptor.CURRENT_USER_ATTRIBUTE);
        return ApiResponse.success(orderService.timeline(orderId, passenger));
    }

    @PostMapping("/orders/{orderId}/rating")
    public ApiResponse<RateOrderResponse> rateOrder(
            @PathVariable Long orderId,
            @Valid @RequestBody RateOrderRequest body,
            HttpServletRequest request
    ) {
        AuthenticatedUser passenger = (AuthenticatedUser) request.getAttribute(
                JwtAuthInterceptor.CURRENT_USER_ATTRIBUTE);
        return ApiResponse.success(orderService.rateOrder(orderId, body, passenger));
    }

    @GetMapping("/orders/{orderId}/driver-location")
    public ApiResponse<PassengerDriverLocationResponse> driverLocation(
            @PathVariable Long orderId,
            HttpServletRequest request
    ) {
        AuthenticatedUser passenger = (AuthenticatedUser) request.getAttribute(
                JwtAuthInterceptor.CURRENT_USER_ATTRIBUTE);
        return ApiResponse.success(driverLocationService.forPassengerOrder(orderId, passenger));
    }

    @GetMapping("/orders/{orderId}/route")
    public ApiResponse<RideRouteResponse> route(
            @PathVariable Long orderId,
            @RequestParam(defaultValue = "TRIP") String phase,
            HttpServletRequest request
    ) {
        AuthenticatedUser passenger = (AuthenticatedUser) request.getAttribute(
                JwtAuthInterceptor.CURRENT_USER_ATTRIBUTE);
        return ApiResponse.success(rideRouteService.forPassenger(orderId, phase, passenger));
    }

    @PostMapping("/orders/{orderId}/pay")
    public ApiResponse<PaymentResponse> payOrder(
            @PathVariable Long orderId,
            @Valid @RequestBody PayOrderRequest body,
            HttpServletRequest request
    ) {
        AuthenticatedUser passenger = (AuthenticatedUser) request.getAttribute(
                JwtAuthInterceptor.CURRENT_USER_ATTRIBUTE);
        return ApiResponse.success(orderService.payOrder(orderId, body.paymentMethod(), passenger));
    }

    @PostMapping("/orders/{orderId}/cancel")
    public ApiResponse<RecentOrderResponse> cancelOrder(
            @PathVariable Long orderId,
            @Valid @RequestBody CancelOrderRequest body,
            HttpServletRequest request
    ) {
        AuthenticatedUser passenger = (AuthenticatedUser) request.getAttribute(
                JwtAuthInterceptor.CURRENT_USER_ATTRIBUTE);
        return ApiResponse.success(orderService.cancelOrder(orderId, body.reason(), passenger));
    }
}

