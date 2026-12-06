package com.rideplatform.order.dto;

import java.util.List;

public record OrderTimelineResponse(
        Long orderId,
        String orderNo,
        String status,
        List<OrderTimelineEventResponse> events
) {
}
