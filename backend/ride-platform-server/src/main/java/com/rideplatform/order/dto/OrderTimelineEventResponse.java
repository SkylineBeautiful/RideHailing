package com.rideplatform.order.dto;

import java.time.LocalDateTime;

public record OrderTimelineEventResponse(
        String fromStatus,
        String toStatus,
        String actorRole,
        String reason,
        LocalDateTime createdAt
) {
}
