package com.rideplatform.admin.dto;

import java.math.BigDecimal;

public record AdminOverviewResponse(
        long totalOrders,
        long dispatchingOrders,
        long activeOrders,
        long completedOrders,
        long onlineDrivers,
        long openSafetyEvents,
        BigDecimal completedRevenue
) {
}

