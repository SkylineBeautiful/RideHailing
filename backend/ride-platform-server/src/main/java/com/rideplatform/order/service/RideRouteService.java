package com.rideplatform.order.service;

import com.rideplatform.common.exception.BusinessException;
import com.rideplatform.driver.dto.PassengerDriverLocationResponse;
import com.rideplatform.driver.service.DriverLocationService;
import com.rideplatform.map.dto.MapPoint;
import com.rideplatform.map.dto.RideRouteResponse;
import com.rideplatform.map.dto.RoutePlan;
import com.rideplatform.map.service.AmapService;
import com.rideplatform.order.dto.PlaceRequest;
import com.rideplatform.order.entity.RideOrder;
import com.rideplatform.order.mapper.RideOrderMapper;
import com.rideplatform.user.security.AuthenticatedUser;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class RideRouteService {

    private final RideOrderMapper orderMapper;
    private final DriverLocationService driverLocationService;
    private final AmapService amapService;

    public RideRouteService(
            RideOrderMapper orderMapper,
            DriverLocationService driverLocationService,
            AmapService amapService
    ) {
        this.orderMapper = orderMapper;
        this.driverLocationService = driverLocationService;
        this.amapService = amapService;
    }

    public RideRouteResponse forPassenger(
            Long orderId,
            String phase,
            AuthenticatedUser passenger
    ) {
        RideOrder order = orderMapper.selectById(orderId);
        if (order == null || !passenger.id().equals(order.getPassengerUserId())) {
            throw new BusinessException(HttpStatus.NOT_FOUND, 40451, "订单不存在");
        }
        return buildRoute(order, phase);
    }

    public RideRouteResponse forDriver(
            Long orderId,
            String phase,
            AuthenticatedUser driver
    ) {
        RideOrder order = orderMapper.selectById(orderId);
        if (order == null || !driver.id().equals(order.getDriverUserId())) {
            throw new BusinessException(HttpStatus.NOT_FOUND, 40450, "订单不存在");
        }
        return buildRoute(order, phase);
    }

    private RideRouteResponse buildRoute(RideOrder order, String phase) {
        String normalizedPhase = phase == null ? "" : phase.trim().toUpperCase();
        PlaceRequest start;
        PlaceRequest end;
        if ("PICKUP".equals(normalizedPhase)) {
            if (order.getDriverUserId() == null) {
                throw new BusinessException(HttpStatus.CONFLICT, 40950, "司机尚未接单");
            }
            PassengerDriverLocationResponse location = driverLocationService
                    .driverLocationForRoute(order.getDriverUserId());
            start = new PlaceRequest("司机当前位置", location.latitude(), location.longitude());
            end = new PlaceRequest(
                    order.getOriginName(),
                    order.getOriginLatitude(),
                    order.getOriginLongitude()
            );
        } else if ("TRIP".equals(normalizedPhase)) {
            start = new PlaceRequest(
                    order.getOriginName(),
                    order.getOriginLatitude(),
                    order.getOriginLongitude()
            );
            end = new PlaceRequest(
                    order.getDestinationName(),
                    order.getDestinationLatitude(),
                    order.getDestinationLongitude()
            );
        } else {
            throw new BusinessException(HttpStatus.BAD_REQUEST, 40050, "路线阶段不合法");
        }

        RoutePlan route = amapService.route(start, end);
        if (route == null || route.polyline().isEmpty()) {
            return new RideRouteResponse(
                    normalizedPhase,
                    "LOCAL_FALLBACK",
                    List.of(
                            new MapPoint(start.longitude(), start.latitude()),
                            new MapPoint(end.longitude(), end.latitude())
                    )
            );
        }
        return new RideRouteResponse(normalizedPhase, route.provider(), route.polyline());
    }
}
