package com.rideplatform.admin.dto;

import com.rideplatform.safety.dto.SafetyEventResponse;
import java.util.List;

public record AdminOrderDetail(
        AdminOrderSummary order,
        List<AdminOrderEvent> events,
        List<AdminDispatchCandidate> candidates,
        List<SafetyEventResponse> safetyEvents,
        AdminPaymentInfo payment,
        AdminRefundInfo refund,
        AdminRatingInfo rating
) {
}

