package com.rideplatform.user.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.rideplatform.common.exception.BusinessException;
import com.rideplatform.driver.entity.DriverProfile;
import com.rideplatform.driver.entity.DriverVehicleBinding;
import com.rideplatform.driver.entity.Vehicle;
import com.rideplatform.driver.mapper.DriverProfileMapper;
import com.rideplatform.driver.mapper.DriverVehicleBindingMapper;
import com.rideplatform.driver.mapper.VehicleMapper;
import com.rideplatform.map.dto.MapPoint;
import com.rideplatform.map.service.AmapService;
import com.rideplatform.order.entity.ServiceCity;
import com.rideplatform.order.entity.ServiceLocation;
import com.rideplatform.order.mapper.ServiceCityMapper;
import com.rideplatform.order.mapper.ServiceLocationMapper;
import com.rideplatform.user.dto.DriverRegisterRequest;
import com.rideplatform.user.dto.DriverRegisterResponse;
import com.rideplatform.user.entity.AppUser;
import com.rideplatform.user.mapper.AppRoleMapper;
import com.rideplatform.user.mapper.AppUserMapper;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class DriverRegistrationService {

    private final AppUserMapper userMapper;
    private final AppRoleMapper roleMapper;
    private final DriverProfileMapper driverProfileMapper;
    private final VehicleMapper vehicleMapper;
    private final DriverVehicleBindingMapper bindingMapper;
    private final ServiceCityMapper cityMapper;
    private final ServiceLocationMapper locationMapper;
    private final PasswordEncoder passwordEncoder;
    private final AmapService amapService;
    private final JdbcTemplate jdbcTemplate;

    public DriverRegistrationService(
            AppUserMapper userMapper,
            AppRoleMapper roleMapper,
            DriverProfileMapper driverProfileMapper,
            VehicleMapper vehicleMapper,
            DriverVehicleBindingMapper bindingMapper,
            ServiceCityMapper cityMapper,
            ServiceLocationMapper locationMapper,
            PasswordEncoder passwordEncoder,
            AmapService amapService,
            JdbcTemplate jdbcTemplate
    ) {
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
        this.driverProfileMapper = driverProfileMapper;
        this.vehicleMapper = vehicleMapper;
        this.bindingMapper = bindingMapper;
        this.cityMapper = cityMapper;
        this.locationMapper = locationMapper;
        this.passwordEncoder = passwordEncoder;
        this.amapService = amapService;
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<ServiceCity> registrationCities() {
        return cityMapper.selectList(new LambdaQueryWrapper<ServiceCity>()
                .eq(ServiceCity::getStatus, "ACTIVE")
                .orderByAsc(ServiceCity::getSortOrder));
    }

    @Transactional
    public DriverRegisterResponse register(DriverRegisterRequest request) {
        Long userCount = userMapper.selectCount(new LambdaQueryWrapper<AppUser>()
                .eq(AppUser::getPhone, request.phone()));
        if (userCount != null && userCount > 0) {
            throw new BusinessException(HttpStatus.CONFLICT, 40960, "该手机号已经注册");
        }
        Long vehicleCount = vehicleMapper.selectCount(new LambdaQueryWrapper<Vehicle>()
                .eq(Vehicle::getPlateNo, request.plateNo()));
        if (vehicleCount != null && vehicleCount > 0) {
            throw new BusinessException(HttpStatus.CONFLICT, 40961, "该车牌号已经存在");
        }
        ServiceCity city = cityMapper.selectById(request.cityId());
        if (city == null || !"ACTIVE".equals(city.getStatus())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, 40060, "该城市暂未开城");
        }

        LocalDateTime now = LocalDateTime.now();
        AppUser user = new AppUser();
        user.setPhone(request.phone());
        user.setDisplayName(request.displayName());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setStatus("ACTIVE");
        user.setCreatedAt(now);
        user.setUpdatedAt(now);
        userMapper.insert(user);
        roleMapper.bindUserRole(user.getId(), roleMapper.findIdByCode("DRIVER"));

        DriverProfile profile = new DriverProfile();
        profile.setUserId(user.getId());
        profile.setCityId(city.getId());
        profile.setAuditStatus("PENDING");
        profile.setWorkStatus("OFFLINE");
        profile.setServiceScore(new BigDecimal("100.00"));
        profile.setRating(new BigDecimal("5.00"));
        profile.setCreatedAt(now);
        profile.setUpdatedAt(now);
        driverProfileMapper.insert(profile);

        Vehicle vehicle = new Vehicle();
        vehicle.setPlateNo(request.plateNo());
        vehicle.setModel(request.model());
        vehicle.setColor(request.color());
        vehicle.setSeats(request.seats());
        vehicle.setStatus("ACTIVE");
        vehicle.setCreatedAt(now);
        vehicleMapper.insert(vehicle);

        DriverVehicleBinding binding = new DriverVehicleBinding();
        binding.setDriverId(profile.getId());
        binding.setVehicleId(vehicle.getId());
        binding.setActive(true);
        binding.setBoundAt(now);
        bindingMapper.insert(binding);

        ServiceLocation defaultLocation = locationMapper.selectOne(
                new LambdaQueryWrapper<ServiceLocation>()
                        .eq(ServiceLocation::getCityId, city.getId())
                        .eq(ServiceLocation::getStatus, "ACTIVE")
                        .last("LIMIT 1"));
        MapPoint center = defaultLocation == null
                ? null
                : new MapPoint(defaultLocation.getLongitude(), defaultLocation.getLatitude());
        if (center == null) {
            try {
                center = amapService.cityCenter(city.getName());
            } catch (BusinessException ignored) {
                // Real location will be reported after the driver logs in.
            }
        }
        if (center != null) {
            jdbcTemplate.update("""
                    INSERT INTO driver_location(driver_user_id, latitude, longitude)
                    VALUES (?, ?, ?)
                    """, user.getId(), center.latitude(), center.longitude());
        }

        return new DriverRegisterResponse(
                user.getId(),
                user.getDisplayName(),
                city.getName(),
                profile.getAuditStatus(),
                "申请已提交，请等待管理员审核"
        );
    }
}
