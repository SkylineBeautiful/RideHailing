package com.rideplatform.dispatch.dto;

import java.util.List;

public record PassengerDispatchExplanationResponse(
        Long orderId,
        String orderNo,
        String status,
        String decisionSummary,
        String acceptedDriverName,
        String acceptedVehiclePlate,
        List<DispatchFactorWeight> weights,
        List<PassengerDispatchCandidate> candidates
) {
}
