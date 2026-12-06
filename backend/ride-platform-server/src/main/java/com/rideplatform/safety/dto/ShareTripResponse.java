package com.rideplatform.safety.dto;

import java.time.LocalDateTime;

public record ShareTripResponse(
        String shareCode,
        String shareUrl,
        LocalDateTime expiresAt
) {
}

