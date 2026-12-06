package com.rideplatform.order.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.rideplatform.order.entity.PriceRule;
import com.rideplatform.order.entity.ServiceCity;
import com.rideplatform.order.entity.ServiceLocation;
import com.rideplatform.order.mapper.PriceRuleMapper;
import com.rideplatform.order.mapper.ServiceCityMapper;
import com.rideplatform.order.mapper.ServiceLocationMapper;
import com.rideplatform.user.entity.AppUser;
import com.rideplatform.user.mapper.AppUserMapper;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Component
@Order(2)
public class OrderDataInitializer implements CommandLineRunner {

    private final ServiceCityMapper cityMapper;
    private final PriceRuleMapper priceRuleMapper;
    private final ServiceLocationMapper locationMapper;
    private final AppUserMapper userMapper;
    private final JdbcTemplate jdbcTemplate;

    public OrderDataInitializer(
            ServiceCityMapper cityMapper,
            PriceRuleMapper priceRuleMapper,
            ServiceLocationMapper locationMapper,
            AppUserMapper userMapper,
            JdbcTemplate jdbcTemplate
    ) {
        this.cityMapper = cityMapper;
        this.priceRuleMapper = priceRuleMapper;
        this.locationMapper = locationMapper;
        this.userMapper = userMapper;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    @Transactional
    public void run(String... args) {
        ServiceCity shanghai = ensureCity("SHA", "上海市", 1);
        ensurePriceRule(shanghai.getId(), "13.00", "3.00", "2.60", "0.50");
        ensureLocations(shanghai.getId(),
                "人民广场", "上海市黄浦区人民大道", "31.230400", "121.473700",
                "上海火车站", "上海市静安区秣陵路", "31.249500", "121.455200",
                "虹桥火车站", "上海市闵行区申贵路", "31.196800", "121.320600",
                "陆家嘴", "上海市浦东新区陆家嘴环路", "31.239700", "121.499800",
                "静安寺", "上海市静安区南京西路", "31.223100", "121.445300");
        ensureDriverAndVehicle(shanghai.getId(), "13800000002", "沪A·R2026", "比亚迪秦 PLUS", "31.228700", "121.451600", "OFFLINE");
        ensureDriverAndVehicle(shanghai.getId(), "13800000003", "沪B·D5218", "大众朗逸", "31.241200", "121.487500", "ONLINE");
        ensureDriverAndVehicle(shanghai.getId(), "13800000004", "沪C·F8366", "丰田卡罗拉", "31.205800", "121.404200", "ONLINE");
        ensureDriverAndVehicle(shanghai.getId(), "13800000005", "沪D·A1930", "别克君威", "31.253600", "121.505100", "ONLINE");
        ensureDriverAndVehicle(shanghai.getId(), "13800000006", "沪E·K7188", "广汽埃安 S", "31.218400", "121.364900", "ONLINE");

        ServiceCity beijing = ensureCity("BJS", "北京市", 2);
        ensurePriceRule(beijing.getId(), "14.00", "3.00", "2.80", "0.60");
        ensureLocations(beijing.getId(),
                "天安门广场", "北京市东城区东长安街", "39.908700", "116.397500",
                "北京西站", "北京市丰台区莲花池东路", "39.895200", "116.322000",
                "北京南站", "北京市丰台区永外大街", "39.865000", "116.378900",
                "三里屯", "北京市朝阳区三里屯路", "39.934500", "116.455100",
                "望京", "北京市朝阳区望京街", "39.996100", "116.474500");
        ensureDriverAndVehicle(beijing.getId(), "13800000007", "京A·R6601", "比亚迪汉", "39.912000", "116.410000", "ONLINE");
        ensureDriverAndVehicle(beijing.getId(), "13800000008", "京B·M7512", "大众帕萨特", "39.880000", "116.360000", "ONLINE");

        ServiceCity guangzhou = ensureCity("CAN", "广州市", 3);
        ensurePriceRule(guangzhou.getId(), "12.00", "3.00", "2.60", "0.55");
        ensureLocations(guangzhou.getId(),
                "广州塔", "广州市海珠区阅江西路", "23.106500", "113.324500",
                "广州南站", "广州市番禺区石壁街道", "22.988700", "113.269000",
                "天河体育中心", "广州市天河区天河路", "23.140500", "113.321400",
                "北京路步行街", "广州市越秀区北京路", "23.129200", "113.264400",
                "白云公园", "广州市白云区齐心路", "23.182900", "113.267300");
        ensureDriverAndVehicle(guangzhou.getId(), "13800000009", "粤A·G3001", "广汽传祺", "23.125000", "113.310000", "ONLINE");
        ensureDriverAndVehicle(guangzhou.getId(), "13800000010", "粤A·H5022", "丰田凯美瑞", "23.020000", "113.280000", "ONLINE");

        ServiceCity shenzhen = ensureCity("SZX", "深圳市", 4);
        ensurePriceRule(shenzhen.getId(), "13.00", "3.00", "2.70", "0.60");
        ensureLocations(shenzhen.getId(),
                "市民中心", "深圳市福田区福中三路", "22.543100", "114.057900",
                "深圳北站", "深圳市龙华区民治街道", "22.609700", "114.029300",
                "世界之窗", "深圳市南山区深南大道", "22.536000", "113.974200",
                "深圳湾公园", "深圳市南山区滨海大道", "22.514600", "113.945000",
                "会展中心", "深圳市福田区福华三路", "22.535600", "114.058900");
        ensureDriverAndVehicle(shenzhen.getId(), "13800000011", "粤B·S8001", "比亚迪唐", "22.550000", "114.040000", "ONLINE");
        ensureDriverAndVehicle(shenzhen.getId(), "13800000012", "粤B·T9022", "小鹏 P7", "22.580000", "114.030000", "ONLINE");
    }

    private ServiceCity ensureCity(String code, String name, int sortOrder) {
        ServiceCity existing = cityMapper.selectOne(new LambdaQueryWrapper<ServiceCity>()
                .eq(ServiceCity::getCode, code)
                .last("LIMIT 1"));
        if (existing != null) {
            return existing;
        }

        ServiceCity city = new ServiceCity();
        city.setCode(code);
        city.setName(name);
        city.setStatus("ACTIVE");
        city.setSortOrder(sortOrder);
        city.setCreatedAt(LocalDateTime.now());
        cityMapper.insert(city);
        return city;
    }

    private void ensurePriceRule(
            Long cityId,
            String baseFare,
            String includedKm,
            String pricePerKm,
            String pricePerMinute
    ) {
        Long count = priceRuleMapper.selectCount(new LambdaQueryWrapper<PriceRule>()
                .eq(PriceRule::getCityId, cityId)
                .eq(PriceRule::getStatus, "ACTIVE"));
        if (count != null && count > 0) {
            return;
        }

        PriceRule rule = new PriceRule();
        rule.setCityId(cityId);
        rule.setBaseFare(new BigDecimal(baseFare));
        rule.setIncludedKm(new BigDecimal(includedKm));
        rule.setPricePerKm(new BigDecimal(pricePerKm));
        rule.setPricePerMinute(new BigDecimal(pricePerMinute));
        rule.setStatus("ACTIVE");
        rule.setEffectiveFrom(LocalDateTime.now());
        priceRuleMapper.insert(rule);
    }

    private void ensureLocations(Long cityId, String... rows) {
        Long count = locationMapper.selectCount(new LambdaQueryWrapper<ServiceLocation>()
                .eq(ServiceLocation::getCityId, cityId));
        if (count != null && count > 0) {
            return;
        }

        for (int index = 0; index + 3 < rows.length; index += 4) {
            insertLocation(cityId, rows[index], rows[index + 1], rows[index + 2], rows[index + 3]);
        }
    }

    private void insertLocation(Long cityId, String name, String address, String latitude, String longitude) {
        ServiceLocation location = new ServiceLocation();
        location.setCityId(cityId);
        location.setName(name);
        location.setAddress(address);
        location.setLatitude(new BigDecimal(latitude));
        location.setLongitude(new BigDecimal(longitude));
        location.setStatus("ACTIVE");
        locationMapper.insert(location);
    }

    private void ensureDriverAndVehicle(
            Long cityId,
            String phone,
            String plateNo,
            String model,
            String latitude,
            String longitude,
            String initialWorkStatus
    ) {
        AppUser driver = userMapper.selectOne(new LambdaQueryWrapper<AppUser>()
                .eq(AppUser::getPhone, phone)
                .last("LIMIT 1"));
        if (driver == null) {
            return;
        }

        Integer driverCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM driver_profile WHERE user_id = ?", Integer.class, driver.getId());
        if (driverCount == null || driverCount == 0) {
            jdbcTemplate.update("""
                    INSERT INTO driver_profile(user_id, city_id, audit_status, work_status, service_score, rating)
                    VALUES (?, ?, 'APPROVED', ?, 98.50, 4.95)
                    """, driver.getId(), cityId, initialWorkStatus);
        }

        Integer vehicleCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM vehicle WHERE plate_no = ?", Integer.class, plateNo);
        Long vehicleId;
        if (vehicleCount == null || vehicleCount == 0) {
            jdbcTemplate.update("""
                    INSERT INTO vehicle(plate_no, model, color, seats, status)
                    VALUES (?, ?, '白色', 5, 'ACTIVE')
                    """, plateNo, model);
        }
        vehicleId = jdbcTemplate.queryForObject(
                "SELECT id FROM vehicle WHERE plate_no = ?", Long.class, plateNo);

        Integer bindingCount = jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM driver_vehicle_binding b
                JOIN driver_profile d ON d.id = b.driver_id
                WHERE d.user_id = ? AND b.vehicle_id = ? AND b.active = TRUE
                """, Integer.class, driver.getId(), vehicleId);
        if (bindingCount == null || bindingCount == 0) {
            Long driverProfileId = jdbcTemplate.queryForObject(
                    "SELECT id FROM driver_profile WHERE user_id = ?", Long.class, driver.getId());
            jdbcTemplate.update(
                    "INSERT INTO driver_vehicle_binding(driver_id, vehicle_id, active) VALUES (?, ?, TRUE)",
                    driverProfileId,
                    vehicleId
            );
        }

        Integer locationCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM driver_location WHERE driver_user_id = ?", Integer.class, driver.getId());
        if (locationCount == null || locationCount == 0) {
            jdbcTemplate.update("""
                    INSERT INTO driver_location(driver_user_id, latitude, longitude)
                    VALUES (?, ?, ?)
                    """, driver.getId(), new BigDecimal(latitude), new BigDecimal(longitude));
        }
    }
}
