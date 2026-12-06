package com.rideplatform.admin.dto;

import java.time.LocalDateTime;

public record AdminRatingInfo(
        Integer rating,
        String comment,
        LocalDateTime createdAt
) {
}
