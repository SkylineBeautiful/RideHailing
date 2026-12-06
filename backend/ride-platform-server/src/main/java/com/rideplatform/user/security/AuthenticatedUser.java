package com.rideplatform.user.security;

import java.util.List;

public record AuthenticatedUser(
        Long id,
        String phone,
        String displayName,
        List<String> roles
) {
}

