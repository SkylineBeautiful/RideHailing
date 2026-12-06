package com.rideplatform.admin.controller;

import com.rideplatform.admin.dto.AdminDriverItem;
import com.rideplatform.admin.dto.AdminCityItem;
import com.rideplatform.admin.dto.AdminPriceRuleItem;
import com.rideplatform.admin.dto.AdminVehicleItem;
import com.rideplatform.admin.dto.AuditDriverRequest;
import com.rideplatform.admin.dto.BindVehicleRequest;
import com.rideplatform.admin.dto.CreateVehicleRequest;
import com.rideplatform.admin.dto.UpdatePriceRuleRequest;
import com.rideplatform.admin.dto.OpenCityRequest;
import com.rideplatform.admin.dto.CityStatusRequest;
import com.rideplatform.admin.service.AdminConfigService;
import com.rideplatform.common.api.ApiResponse;
import com.rideplatform.user.security.AuthenticatedUser;
import com.rideplatform.user.security.JwtAuthInterceptor;
import com.rideplatform.map.dto.GeoCityOption;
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
@RequestMapping("/api/admin")
public class AdminConfigController {

    private final AdminConfigService configService;

    public AdminConfigController(AdminConfigService configService) {
        this.configService = configService;
    }

    @GetMapping("/drivers")
    public ApiResponse<List<AdminDriverItem>> drivers() {
        return ApiResponse.success(configService.drivers());
    }

    @PutMapping("/drivers/{userId}/audit")
    public ApiResponse<Void> auditDriver(
            @PathVariable Long userId,
            @Valid @RequestBody AuditDriverRequest body,
            HttpServletRequest request
    ) {
        configService.auditDriver(userId, body, principal(request));
        return ApiResponse.success(null);
    }

    @PutMapping("/drivers/{userId}/vehicle")
    public ApiResponse<Void> bindVehicle(
            @PathVariable Long userId,
            @Valid @RequestBody BindVehicleRequest body,
            HttpServletRequest request
    ) {
        configService.bindVehicle(userId, body.vehicleId(), principal(request));
        return ApiResponse.success(null);
    }

    @GetMapping("/vehicles")
    public ApiResponse<List<AdminVehicleItem>> vehicles() {
        return ApiResponse.success(configService.vehicles());
    }

    @PostMapping("/vehicles")
    public ApiResponse<AdminVehicleItem> createVehicle(
            @Valid @RequestBody CreateVehicleRequest body,
            HttpServletRequest request
    ) {
        return ApiResponse.success(configService.createVehicle(body, principal(request)));
    }

    @GetMapping("/price-rules")
    public ApiResponse<List<AdminPriceRuleItem>> priceRules() {
        return ApiResponse.success(configService.priceRules());
    }

    @GetMapping("/cities")
    public ApiResponse<List<AdminCityItem>> cities() {
        return ApiResponse.success(configService.cities());
    }

    @GetMapping("/geo/cities")
    public ApiResponse<List<GeoCityOption>> searchCities(@RequestParam String keywords) {
        return ApiResponse.success(configService.searchAvailableCities(keywords));
    }

    @PostMapping("/cities")
    public ApiResponse<AdminCityItem> openCity(
            @Valid @RequestBody OpenCityRequest body,
            HttpServletRequest request
    ) {
        return ApiResponse.success(configService.openCity(body, principal(request)));
    }

    @PutMapping("/cities/{cityId}/status")
    public ApiResponse<Void> updateCityStatus(
            @PathVariable Long cityId,
            @Valid @RequestBody CityStatusRequest body,
            HttpServletRequest request
    ) {
        configService.updateCityStatus(cityId, body.status(), principal(request));
        return ApiResponse.success(null);
    }

    @PutMapping("/price-rules/{ruleId}")
    public ApiResponse<Void> updatePriceRule(
            @PathVariable Long ruleId,
            @Valid @RequestBody UpdatePriceRuleRequest body,
            HttpServletRequest request
    ) {
        configService.updatePriceRule(ruleId, body, principal(request));
        return ApiResponse.success(null);
    }

    private AuthenticatedUser principal(HttpServletRequest request) {
        return (AuthenticatedUser) request.getAttribute(JwtAuthInterceptor.CURRENT_USER_ATTRIBUTE);
    }
}
