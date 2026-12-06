package com.rideplatform.dispatch.dto;

public record DispatchFactorWeight(
        String code,
        String label,
        int percent,
        String explanation
) {
}
