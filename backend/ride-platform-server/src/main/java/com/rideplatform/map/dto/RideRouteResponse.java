package com.rideplatform.map.dto;

import java.util.List;

public record RideRouteResponse(
        String phase,
        String provider,
        List<MapPoint> polyline
) {
}
