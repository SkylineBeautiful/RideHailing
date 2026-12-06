package com.rideplatform.safety.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.rideplatform.common.exception.BusinessException;
import com.rideplatform.order.entity.RideOrder;
import com.rideplatform.order.mapper.RideOrderMapper;
import com.rideplatform.safety.dto.ReportSafetyEventRequest;
import com.rideplatform.safety.dto.ResolveSafetyEventRequest;
import com.rideplatform.safety.dto.SafetyEventResponse;
import com.rideplatform.safety.dto.ShareTripResponse;
import com.rideplatform.safety.dto.SharedTripResponse;
import com.rideplatform.safety.entity.SafetyEvent;
import com.rideplatform.safety.entity.TripShare;
import com.rideplatform.safety.mapper.SafetyEventMapper;
import com.rideplatform.safety.mapper.TripShareMapper;
import com.rideplatform.user.security.AuthenticatedUser;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class SafetyService {

    private static final String SHARE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final TripShareMapper shareMapper;
    private final SafetyEventMapper safetyEventMapper;
    private final RideOrderMapper orderMapper;
    private final JdbcTemplate jdbcTemplate;

    public SafetyService(
            TripShareMapper shareMapper,
            SafetyEventMapper safetyEventMapper,
            RideOrderMapper orderMapper,
            JdbcTemplate jdbcTemplate
    ) {
        this.shareMapper = shareMapper;
        this.safetyEventMapper = safetyEventMapper;
        this.orderMapper = orderMapper;
        this.jdbcTemplate = jdbcTemplate;
    }

    public ShareTripResponse createOrGetShare(Long orderId, AuthenticatedUser passenger) {
        RideOrder order = requirePassengerOrder(orderId, passenger.id());
        if (!isShareable(order.getStatus())) {
            throw new BusinessException(HttpStatus.CONFLICT, 40930, "当前订单状态不能分享行程");
        }

        TripShare share = shareMapper.selectOne(new LambdaQueryWrapper<TripShare>()
                .eq(TripShare::getOrderId, orderId)
                .last("LIMIT 1"));
        LocalDateTime now = LocalDateTime.now();
        if (share == null || share.getExpiresAt().isBefore(now)) {
            if (share != null) {
                shareMapper.deleteById(share.getId());
            }
            share = new TripShare();
            share.setOrderId(orderId);
            share.setPassengerUserId(passenger.id());
            share.setShareCode(createShareCode());
            share.setCreatedAt(now);
            share.setExpiresAt(now.plusHours(4));
            shareMapper.insert(share);
        }

        return new ShareTripResponse(
                share.getShareCode(),
                "/share/" + share.getShareCode(),
                share.getExpiresAt()
        );
    }

    public SharedTripResponse publicTrip(String shareCode) {
        TripShare share = shareMapper.selectOne(new LambdaQueryWrapper<TripShare>()
                .eq(TripShare::getShareCode, shareCode)
                .last("LIMIT 1"));
        if (share == null || share.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new BusinessException(HttpStatus.NOT_FOUND, 40440, "行程分享已失效");
        }

        RideOrder order = orderMapper.selectById(share.getOrderId());
        if (order == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, 40441, "订单不存在");
        }

        List<java.util.Map<String, Object>> driverRows = jdbcTemplate.queryForList("""
                SELECT u.display_name, vehicle.plate_no
                FROM app_user u
                LEFT JOIN driver_profile dp ON dp.user_id = u.id
                LEFT JOIN driver_vehicle_binding binding
                       ON binding.driver_id = dp.id AND binding.active = TRUE
                LEFT JOIN vehicle ON vehicle.id = binding.vehicle_id
                WHERE u.id = ?
                LIMIT 1
                """, order.getDriverUserId());

        String driverName = driverRows.isEmpty() ? null : String.valueOf(driverRows.get(0).get("display_name"));
        String plateNo = driverRows.isEmpty() ? null : String.valueOf(driverRows.get(0).get("plate_no"));
        return new SharedTripResponse(
                order.getOrderNo(),
                order.getOriginName(),
                order.getDestinationName(),
                order.getStatus(),
                driverName,
                plateNo,
                share.getExpiresAt()
        );
    }

    public SafetyEventResponse report(Long orderId, AuthenticatedUser driver, ReportSafetyEventRequest request) {
        RideOrder order = orderMapper.selectById(orderId);
        if (order == null || !driver.id().equals(order.getDriverUserId())) {
            throw new BusinessException(HttpStatus.NOT_FOUND, 40442, "当前司机没有该行程");
        }
        if (!List.of("PICKUP_ARRIVED", "IN_TRIP", "DROPOFF_ARRIVED").contains(order.getStatus())) {
            throw new BusinessException(HttpStatus.CONFLICT, 40931, "当前行程状态不能上报安全事件");
        }

        SafetyEvent event = new SafetyEvent();
        event.setOrderId(orderId);
        event.setEventType(request.eventType());
        event.setSeverity("HIGH");
        event.setStatus("OPEN");
        event.setDescription(request.description());
        event.setDetectedAt(LocalDateTime.now());
        safetyEventMapper.insert(event);
        return toResponse(event);
    }

    public SafetyEventResponse resolve(
            Long eventId,
            AuthenticatedUser admin,
            ResolveSafetyEventRequest request
    ) {
        SafetyEvent event = safetyEventMapper.selectById(eventId);
        if (event == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, 40443, "安全事件不存在");
        }
        if ("RESOLVED".equals(event.getStatus())) {
            return toResponse(event);
        }
        event.setStatus("RESOLVED");
        event.setHandledByUserId(admin.id());
        event.setHandledAt(LocalDateTime.now());
        event.setResolution(request.resolution());
        safetyEventMapper.updateById(event);
        return toResponse(event);
    }

    public List<SafetyEventResponse> listByOrder(Long orderId) {
        return safetyEventMapper.selectList(new LambdaQueryWrapper<SafetyEvent>()
                        .eq(SafetyEvent::getOrderId, orderId)
                        .orderByDesc(SafetyEvent::getDetectedAt))
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private RideOrder requirePassengerOrder(Long orderId, Long passengerId) {
        RideOrder order = orderMapper.selectById(orderId);
        if (order == null || !passengerId.equals(order.getPassengerUserId())) {
            throw new BusinessException(HttpStatus.NOT_FOUND, 40444, "订单不存在");
        }
        return order;
    }

    private boolean isShareable(String status) {
        return List.of(
                "ACCEPTED", "PICKUP_ARRIVED", "IN_TRIP", "DROPOFF_ARRIVED", "PENDING_PAYMENT"
        ).contains(status);
    }

    private String createShareCode() {
        StringBuilder code = new StringBuilder(8);
        for (int index = 0; index < 8; index++) {
            code.append(SHARE_ALPHABET.charAt(RANDOM.nextInt(SHARE_ALPHABET.length())));
        }
        return code.toString();
    }

    private SafetyEventResponse toResponse(SafetyEvent event) {
        return new SafetyEventResponse(
                event.getId(),
                event.getOrderId(),
                event.getEventType(),
                event.getSeverity(),
                event.getStatus(),
                event.getDescription(),
                event.getDetectedAt(),
                event.getHandledAt(),
                event.getResolution()
        );
    }
}

