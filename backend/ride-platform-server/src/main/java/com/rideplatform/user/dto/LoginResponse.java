package com.rideplatform.user.dto;

public record LoginResponse(
        String token,
        long expiresInSeconds,
        CurrentUserResponse user
) {
}

