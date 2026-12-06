package com.rideplatform.safety.dto;

import java.time.LocalDateTime;

public record SafetyEventResponse(
        Long id,
        Long orderId,
        String eventType,
        String severity,
        String status,
        String description,
        LocalDateTime detectedAt,
        LocalDateTime handledAt,
        String resolution
) {
}

