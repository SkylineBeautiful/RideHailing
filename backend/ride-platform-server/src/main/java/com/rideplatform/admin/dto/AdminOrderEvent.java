package com.rideplatform.admin.dto;

import java.time.LocalDateTime;

public record AdminOrderEvent(
        String fromStatus,
        String toStatus,
        String actorRole,
        String reason,
        LocalDateTime createdAt
) {
}

