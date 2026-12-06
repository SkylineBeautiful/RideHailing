package com.rideplatform.driver.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.rideplatform.common.exception.BusinessException;
import com.rideplatform.driver.dto.DriverLocationRequest;
import com.rideplatform.driver.dto.DriverLocationResponse;
import com.rideplatform.driver.dto.PassengerDriverLocationResponse;
import com.rideplatform.driver.entity.DriverProfile;
import com.rideplatform.driver.mapper.DriverProfileMapper;
import com.rideplatform.order.entity.RideOrder;
import com.rideplatform.order.mapper.RideOrderMapper;
import com.rideplatform.user.security.AuthenticatedUser;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class DriverLocationService {

    private final JdbcTemplate jdbcTemplate;
    private final DriverProfileMapper driverProfileMapper;
    private final RideOrderMapper orderMapper;

    public DriverLocationService(
            JdbcTemplate jdbcTemplate,
            DriverProfileMapper driverProfileMapper,
            RideOrderMapper orderMapper
    ) {
        this.jdbcTemplate = jdbcTemplate;
        this.driverProfileMapper = driverProfileMapper;
        this.orderMapper = orderMapper;
    }

    public DriverLocationResponse report(AuthenticatedUser driver, DriverLocationRequest request) {
        DriverProfile profile = driverProfileMapper.selectOne(new LambdaQueryWrapper<DriverProfile>()
                .eq(DriverProfile::getUserId, driver.id())
                .last("LIMIT 1"));
        if (profile == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, 40440, "司机资料不存在");
        }
        LocalDateTime now = LocalDateTime.now();
        int updated = jdbcTemplate.update("""
                UPDATE driver_location
                SET latitude = ?, longitude = ?, updated_at = ?
                WHERE driver_user_id = ?
                """, request.latitude(), request.longitude(), Timestamp.valueOf(now), driver.id());
        if (updated == 0) {
            jdbcTemplate.update("""
                    INSERT INTO driver_location(driver_user_id, latitude, longitude, updated_at)
                    VALUES (?, ?, ?, ?)
                    """, driver.id(), request.latitude(), request.longitude(), Timestamp.valueOf(now));
        }
        return new DriverLocationResponse(request.latitude(), request.longitude(), now);
    }

    public PassengerDriverLocationResponse forPassengerOrder(
            Long orderId,
            AuthenticatedUser passenger
    ) {
        RideOrder order = orderMapper.selectById(orderId);
        if (order == null || !order.getPassengerUserId().equals(passenger.id())) {
            throw new BusinessException(HttpStatus.NOT_FOUND, 40441, "订单不存在");
        }
        if (order.getDriverUserId() == null) {
            throw new BusinessException(HttpStatus.CONFLICT, 40941, "司机尚未接单");
        }
        if (!List.of("ACCEPTED", "PICKUP_ARRIVED", "IN_TRIP", "DROPOFF_ARRIVED", "PENDING_PAYMENT")
                .contains(order.getStatus())) {
            throw new BusinessException(HttpStatus.CONFLICT, 40942, "当前订单没有可展示的司机位置");
        }

        List<PassengerDriverLocationResponse> locations = jdbcTemplate.query("""
                SELECT dl.latitude, dl.longitude, dl.updated_at,
                       driver_user.display_name,
                       vehicle.plate_no
                FROM driver_location dl
                JOIN app_user driver_user ON driver_user.id = dl.driver_user_id
                LEFT JOIN driver_profile profile ON profile.user_id = dl.driver_user_id
                LEFT JOIN driver_vehicle_binding binding
                       ON binding.driver_id = profile.id AND binding.active = TRUE
                LEFT JOIN vehicle vehicle ON vehicle.id = binding.vehicle_id
                WHERE dl.driver_user_id = ?
                ORDER BY binding.bound_at DESC
                LIMIT 1
                """, (rs, rowNum) -> new PassengerDriverLocationResponse(
                order.getDriverUserId(),
                rs.getString("display_name"),
                rs.getString("plate_no"),
                rs.getBigDecimal("latitude"),
                rs.getBigDecimal("longitude"),
                order.getStatus(),
                toLocalDateTime(rs.getTimestamp("updated_at"))
        ), order.getDriverUserId());
        if (locations.isEmpty()) {
            throw new BusinessException(HttpStatus.NOT_FOUND, 40442, "司机还没有上报位置");
        }
        return locations.get(0);
    }

    public PassengerDriverLocationResponse driverLocationForRoute(Long driverUserId) {
        List<PassengerDriverLocationResponse> locations = jdbcTemplate.query("""
                SELECT dl.latitude, dl.longitude, dl.updated_at,
                       driver_user.display_name,
                       vehicle.plate_no
                FROM driver_location dl
                JOIN app_user driver_user ON driver_user.id = dl.driver_user_id
                LEFT JOIN driver_profile profile ON profile.user_id = dl.driver_user_id
                LEFT JOIN driver_vehicle_binding binding
                       ON binding.driver_id = profile.id AND binding.active = TRUE
                LEFT JOIN vehicle vehicle ON vehicle.id = binding.vehicle_id
                WHERE dl.driver_user_id = ?
                ORDER BY binding.bound_at DESC
                LIMIT 1
                """, (rs, rowNum) -> new PassengerDriverLocationResponse(
                driverUserId,
                rs.getString("display_name"),
                rs.getString("plate_no"),
                rs.getBigDecimal("latitude"),
                rs.getBigDecimal("longitude"),
                null,
                toLocalDateTime(rs.getTimestamp("updated_at"))
        ), driverUserId);
        if (locations.isEmpty()) {
            throw new BusinessException(HttpStatus.NOT_FOUND, 40443, "司机还没有上报位置");
        }
        return locations.get(0);
    }

    private LocalDateTime toLocalDateTime(Timestamp timestamp) {
        return timestamp == null ? null : timestamp.toLocalDateTime();
    }
}
