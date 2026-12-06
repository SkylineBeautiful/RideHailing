package com.rideplatform.user.dto;

import java.util.List;

public record CurrentUserResponse(
        Long id,
        String phone,
        String displayName,
        List<String> roles
) {
}

