package com.rideplatform.map.dto;

public record MapClientConfigResponse(
        boolean enabled,
        String jsKey,
        String securityCode
) {
}

