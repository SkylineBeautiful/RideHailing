package com.rideplatform.driver.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.rideplatform.order.dto.CityOption;
import com.rideplatform.common.exception.BusinessException;
import com.rideplatform.dispatch.service.DispatchService;
import com.rideplatform.driver.dto.DriverOrderResponse;
import com.rideplatform.driver.dto.DriverWorkspaceResponse;
import com.rideplatform.driver.entity.DriverProfile;
import com.rideplatform.driver.entity.DriverVehicleBinding;
import com.rideplatform.driver.entity.Vehicle;
import com.rideplatform.driver.mapper.DriverProfileMapper;
import com.rideplatform.driver.mapper.DriverVehicleBindingMapper;
import com.rideplatform.driver.mapper.VehicleMapper;
import com.rideplatform.map.dto.MapPoint;
import com.rideplatform.map.service.AmapService;
import com.rideplatform.order.entity.OrderEvent;
import com.rideplatform.order.entity.RideOrder;
import com.rideplatform.order.entity.ServiceCity;
import com.rideplatform.order.entity.ServiceLocation;
import com.rideplatform.order.mapper.OrderEventMapper;
import com.rideplatform.order.mapper.RideOrderMapper;
import com.rideplatform.order.mapper.ServiceCityMapper;
import com.rideplatform.order.mapper.ServiceLocationMapper;
import com.rideplatform.user.entity.AppUser;
import com.rideplatform.user.mapper.AppUserMapper;
import com.rideplatform.user.security.AuthenticatedUser;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class DriverService {

    private static final List<String> ACTIVE_ORDER_STATUSES = List.of(
            "ACCEPTED", "PICKUP_ARRIVED", "IN_TRIP", "DROPOFF_ARRIVED", "PENDING_PAYMENT"
    );
    private static final Map<String, Transition> TRANSITIONS = Map.of(
            "ARRIVE_PICKUP", new Transition("ACCEPTED", "PICKUP_ARRIVED", "司机已到达上车点"),
            "START_TRIP", new Transition("PICKUP_ARRIVED", "IN_TRIP", "乘客上车，行程开始"),
            "ARRIVE_DESTINATION", new Transition("IN_TRIP", "DROPOFF_ARRIVED", "司机已到达目的地"),
            "REQUEST_PAYMENT", new Transition("DROPOFF_ARRIVED", "PENDING_PAYMENT", "司机发起收款")
    );

    private final DriverProfileMapper driverProfileMapper;
    private final DriverVehicleBindingMapper bindingMapper;
    private final VehicleMapper vehicleMapper;
    private final RideOrderMapper orderMapper;
    private final OrderEventMapper eventMapper;
    private final ServiceCityMapper cityMapper;
    private final ServiceLocationMapper locationMapper;
    private final AppUserMapper userMapper;
    private final DispatchService dispatchService;
    private final JdbcTemplate jdbcTemplate;
    private final AmapService amapService;

    public DriverService(
            DriverProfileMapper driverProfileMapper,
            DriverVehicleBindingMapper bindingMapper,
            VehicleMapper vehicleMapper,
            RideOrderMapper orderMapper,
            OrderEventMapper eventMapper,
            ServiceCityMapper cityMapper,
            ServiceLocationMapper locationMapper,
            AppUserMapper userMapper,
            DispatchService dispatchService,
            JdbcTemplate jdbcTemplate,
            AmapService amapService
    ) {
        this.driverProfileMapper = driverProfileMapper;
        this.bindingMapper = bindingMapper;
        this.vehicleMapper = vehicleMapper;
        this.orderMapper = orderMapper;
        this.eventMapper = eventMapper;
        this.cityMapper = cityMapper;
        this.locationMapper = locationMapper;
        this.userMapper = userMapper;
        this.dispatchService = dispatchService;
        this.jdbcTemplate = jdbcTemplate;
        this.amapService = amapService;
    }

    public DriverWorkspaceResponse workspace(AuthenticatedUser driver) {
        DriverProfile profile = requireProfile(driver.id());
        ServiceCity city = cityMapper.selectById(profile.getCityId());
        Vehicle vehicle = requireVehicle(profile.getId());
        List<java.util.Map<String, Object>> locationRows = jdbcTemplate.queryForList("""
                SELECT latitude, longitude
                FROM driver_location
                WHERE driver_user_id = ?
                LIMIT 1
                """, driver.id());
        BigDecimal currentLatitude = locationRows.isEmpty()
                ? null
                : (BigDecimal) locationRows.get(0).get("latitude");
        BigDecimal currentLongitude = locationRows.isEmpty()
                ? null
                : (BigDecimal) locationRows.get(0).get("longitude");

        return new DriverWorkspaceResponse(
                profile.getCityId(),
                driver.displayName(),
                city == null ? "未配置城市" : city.getName(),
                vehicle.getPlateNo(),
                vehicle.getModel(),
                profile.getAuditStatus(),
                profile.getWorkStatus(),
                profile.getServiceScore(),
                profile.getRating(),
                currentLatitude,
                currentLongitude
        );
    }

    public List<CityOption> listCities() {
        return cityMapper.selectList(new LambdaQueryWrapper<ServiceCity>()
                        .eq(ServiceCity::getStatus, "ACTIVE")
                        .orderByAsc(ServiceCity::getSortOrder))
                .stream()
                .map(city -> new CityOption(city.getId(), city.getCode(), city.getName()))
                .toList();
    }

    @Transactional
    public DriverWorkspaceResponse setCity(AuthenticatedUser driver, Long cityId) {
        DriverProfile profile = requireProfile(driver.id());
        if (currentOrder(driver.id()) != null) {
            throw new BusinessException(HttpStatus.CONFLICT, 40916, "有进行中的订单时不能切换城市");
        }
        ServiceCity city = cityMapper.selectById(cityId);
        if (city == null || !"ACTIVE".equals(city.getStatus())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, 40022, "该城市暂未开通服务");
        }

        profile.setCityId(cityId);
        profile.setUpdatedAt(LocalDateTime.now());
        driverProfileMapper.updateById(profile);

        ServiceLocation location = locationMapper.selectOne(new LambdaQueryWrapper<ServiceLocation>()
                .eq(ServiceLocation::getCityId, cityId)
                .eq(ServiceLocation::getStatus, "ACTIVE")
                .last("LIMIT 1"));
        MapPoint center = location == null
                ? null
                : new MapPoint(location.getLongitude(), location.getLatitude());
        if (center == null) {
            try {
                center = amapService.cityCenter(city.getName());
            } catch (BusinessException ignored) {
                // A driver can still switch city; the next real location report will set the position.
            }
        }
        if (center != null) {
            int updated = jdbcTemplate.update("""
                    UPDATE driver_location
                    SET latitude = ?, longitude = ?, updated_at = CURRENT_TIMESTAMP
                    WHERE driver_user_id = ?
                    """, center.latitude(), center.longitude(), driver.id());
            if (updated == 0) {
                jdbcTemplate.update("""
                        INSERT INTO driver_location(driver_user_id, latitude, longitude)
                        VALUES (?, ?, ?)
                        """, driver.id(), center.latitude(), center.longitude());
            }
        }
        return workspace(driver);
    }

    @Transactional
    public DriverWorkspaceResponse setWorkStatus(AuthenticatedUser driver, String workStatus) {
        DriverProfile profile = requireProfile(driver.id());
        if (!"APPROVED".equals(profile.getAuditStatus())) {
            throw new BusinessException(HttpStatus.FORBIDDEN, 40310, "司机资质尚未审核通过");
        }
        requireVehicle(profile.getId());
        if ("ONLINE".equals(workStatus) && currentOrder(profile.getUserId()) != null) {
            throw new BusinessException(HttpStatus.CONFLICT, 40910, "当前仍有进行中的订单");
        }

        profile.setWorkStatus(workStatus);
        profile.setUpdatedAt(LocalDateTime.now());
        driverProfileMapper.updateById(profile);
        return workspace(driver);
    }

    public List<DriverOrderResponse> pendingOrders(AuthenticatedUser driver) {
        DriverProfile profile = requireProfile(driver.id());
        if (!"ONLINE".equals(profile.getWorkStatus())) {
            return List.of();
        }

        return orderMapper.selectList(new LambdaQueryWrapper<RideOrder>()
                        .eq(RideOrder::getCityId, profile.getCityId())
                        .eq(RideOrder::getStatus, "DISPATCHING")
                        .isNull(RideOrder::getDriverUserId)
                        .orderByAsc(RideOrder::getCreatedAt)
                        .last("LIMIT 20"))
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public DriverOrderResponse acceptOrder(AuthenticatedUser driver, Long orderId) {
        DriverProfile profile = requireOnlineDriver(driver.id());
        if (currentOrder(driver.id()) != null) {
            throw new BusinessException(HttpStatus.CONFLICT, 40911, "司机已有进行中的订单");
        }

        LocalDateTime now = LocalDateTime.now();
        int updated = orderMapper.update(null, new LambdaUpdateWrapper<RideOrder>()
                .eq(RideOrder::getId, orderId)
                .eq(RideOrder::getCityId, profile.getCityId())
                .eq(RideOrder::getStatus, "DISPATCHING")
                .isNull(RideOrder::getDriverUserId)
                .set(RideOrder::getDriverUserId, driver.id())
                .set(RideOrder::getStatus, "ACCEPTED")
                .set(RideOrder::getUpdatedAt, now));
        if (updated == 0) {
            throw new BusinessException(HttpStatus.CONFLICT, 40912, "订单已被其他司机接走或状态已变化");
        }

        RideOrder order = orderMapper.selectById(orderId);
        dispatchService.markSelected(orderId, driver.id());
        appendEvent(order, "DISPATCHING", "ACCEPTED", driver, "司机接单");
        return toResponse(order);
    }

    @Transactional
    public DriverOrderResponse advanceOrder(AuthenticatedUser driver, Long orderId, String action) {
        requireOnlineDriver(driver.id());
        Transition transition = TRANSITIONS.get(action);
        if (transition == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, 40020, "订单操作不合法");
        }

        LocalDateTime now = LocalDateTime.now();
        int updated = orderMapper.update(null, new LambdaUpdateWrapper<RideOrder>()
                .eq(RideOrder::getId, orderId)
                .eq(RideOrder::getDriverUserId, driver.id())
                .eq(RideOrder::getStatus, transition.from())
                .set(RideOrder::getStatus, transition.to())
                .set(RideOrder::getUpdatedAt, now));
        if (updated == 0) {
            throw new BusinessException(HttpStatus.CONFLICT, 40913, "订单状态已变化，请刷新后重试");
        }

        RideOrder order = orderMapper.selectById(orderId);
        appendEvent(order, transition.from(), transition.to(), driver, transition.reason());
        return toResponse(order);
    }

    public DriverOrderResponse currentOrder(AuthenticatedUser driver) {
        return currentOrder(driver.id());
    }

    private DriverOrderResponse currentOrder(Long driverUserId) {
        RideOrder order = orderMapper.selectOne(new LambdaQueryWrapper<RideOrder>()
                .eq(RideOrder::getDriverUserId, driverUserId)
                .in(RideOrder::getStatus, ACTIVE_ORDER_STATUSES)
                .orderByDesc(RideOrder::getUpdatedAt)
                .last("LIMIT 1"));
        return order == null ? null : toResponse(order);
    }

    private DriverProfile requireProfile(Long userId) {
        DriverProfile profile = driverProfileMapper.selectOne(new LambdaQueryWrapper<DriverProfile>()
                .eq(DriverProfile::getUserId, userId)
                .last("LIMIT 1"));
        if (profile == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, 40410, "司机资料不存在");
        }
        return profile;
    }

    private DriverProfile requireOnlineDriver(Long userId) {
        DriverProfile profile = requireProfile(userId);
        if (!"APPROVED".equals(profile.getAuditStatus()) || !"ONLINE".equals(profile.getWorkStatus())) {
            throw new BusinessException(HttpStatus.CONFLICT, 40914, "请先完成审核并上线接单");
        }
        return profile;
    }

    private Vehicle requireVehicle(Long driverProfileId) {
        DriverVehicleBinding binding = bindingMapper.selectOne(new LambdaQueryWrapper<DriverVehicleBinding>()
                .eq(DriverVehicleBinding::getDriverId, driverProfileId)
                .eq(DriverVehicleBinding::getActive, true)
                .orderByDesc(DriverVehicleBinding::getBoundAt)
                .last("LIMIT 1"));
        Vehicle vehicle = binding == null ? null : vehicleMapper.selectById(binding.getVehicleId());
        if (vehicle == null || !"ACTIVE".equals(vehicle.getStatus())) {
            throw new BusinessException(HttpStatus.CONFLICT, 40915, "司机尚未绑定有效车辆");
        }
        return vehicle;
    }

    private DriverOrderResponse toResponse(RideOrder order) {
        AppUser passenger = userMapper.selectById(order.getPassengerUserId());
        return new DriverOrderResponse(
                order.getId(),
                order.getOrderNo(),
                passenger == null ? "乘客" : passenger.getDisplayName(),
                order.getOriginName(),
                order.getOriginLatitude(),
                order.getOriginLongitude(),
                order.getDestinationName(),
                order.getDestinationLatitude(),
                order.getDestinationLongitude(),
                order.getDistanceKm(),
                order.getDurationMinutes(),
                order.getTotalFare(),
                order.getStatus(),
                order.getCreatedAt()
        );
    }

    private void appendEvent(
            RideOrder order,
            String fromStatus,
            String toStatus,
            AuthenticatedUser driver,
            String reason
    ) {
        OrderEvent event = new OrderEvent();
        event.setOrderId(order.getId());
        event.setFromStatus(fromStatus);
        event.setToStatus(toStatus);
        event.setActorUserId(driver.id());
        event.setActorRole("DRIVER");
        event.setReason(Objects.requireNonNullElse(reason, "司机更新订单状态"));
        event.setCreatedAt(LocalDateTime.now());
        eventMapper.insert(event);
    }

    private record Transition(String from, String to, String reason) {
    }
}

