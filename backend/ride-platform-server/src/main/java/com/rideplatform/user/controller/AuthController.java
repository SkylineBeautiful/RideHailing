package com.rideplatform.user.controller;

import com.rideplatform.common.api.ApiResponse;
import com.rideplatform.user.dto.CurrentUserResponse;
import com.rideplatform.order.dto.CityOption;
import com.rideplatform.user.dto.DriverRegisterRequest;
import com.rideplatform.user.dto.DriverRegisterResponse;
import com.rideplatform.user.dto.LoginRequest;
import com.rideplatform.user.dto.LoginResponse;
import com.rideplatform.user.security.AuthenticatedUser;
import com.rideplatform.user.security.JwtAuthInterceptor;
import com.rideplatform.user.service.AuthService;
import com.rideplatform.user.service.DriverRegistrationService;
import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final DriverRegistrationService driverRegistrationService;

    public AuthController(
            AuthService authService,
            DriverRegistrationService driverRegistrationService
    ) {
        this.authService = authService;
        this.driverRegistrationService = driverRegistrationService;
    }

    @PostMapping("/login")
    public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.success(authService.login(request));
    }

    @GetMapping("/me")
    public ApiResponse<CurrentUserResponse> me(HttpServletRequest request) {
        AuthenticatedUser user = (AuthenticatedUser) request.getAttribute(
                JwtAuthInterceptor.CURRENT_USER_ATTRIBUTE);
        return ApiResponse.success(authService.currentUser(user));
    }

    @GetMapping("/register/cities")
    public ApiResponse<List<CityOption>> registrationCities() {
        return ApiResponse.success(driverRegistrationService.registrationCities().stream()
                .map(city -> new CityOption(city.getId(), city.getCode(), city.getName()))
                .toList());
    }

    @PostMapping("/register/driver")
    public ApiResponse<DriverRegisterResponse> registerDriver(
            @Valid @RequestBody DriverRegisterRequest request
    ) {
        return ApiResponse.success(driverRegistrationService.register(request));
    }
}

