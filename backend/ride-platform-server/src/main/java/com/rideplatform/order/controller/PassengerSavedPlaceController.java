package com.rideplatform.order.controller;

import com.rideplatform.common.api.ApiResponse;
import com.rideplatform.order.dto.SavedPlaceRequest;
import com.rideplatform.order.dto.SavedPlaceResponse;
import com.rideplatform.order.service.SavedPlaceService;
import com.rideplatform.user.security.AuthenticatedUser;
import com.rideplatform.user.security.JwtAuthInterceptor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/passenger/saved-places")
public class PassengerSavedPlaceController {

    private final SavedPlaceService savedPlaceService;

    public PassengerSavedPlaceController(SavedPlaceService savedPlaceService) {
        this.savedPlaceService = savedPlaceService;
    }

    @GetMapping
    public ApiResponse<List<SavedPlaceResponse>> list(HttpServletRequest request) {
        return ApiResponse.success(savedPlaceService.list(currentUser(request)));
    }

    @PostMapping
    public ApiResponse<SavedPlaceResponse> save(
            @Valid @RequestBody SavedPlaceRequest body,
            HttpServletRequest request
    ) {
        return ApiResponse.success(savedPlaceService.save(body, currentUser(request)));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id, HttpServletRequest request) {
        savedPlaceService.delete(id, currentUser(request));
        return ApiResponse.success(null);
    }

    private AuthenticatedUser currentUser(HttpServletRequest request) {
        return (AuthenticatedUser) request.getAttribute(JwtAuthInterceptor.CURRENT_USER_ATTRIBUTE);
    }
}
