package com.rideplatform.admin.service;

import com.rideplatform.admin.dto.AdminDriverItem;
import com.rideplatform.admin.dto.AdminCityItem;
import com.rideplatform.admin.dto.AdminPriceRuleItem;
import com.rideplatform.admin.dto.AdminVehicleItem;
import com.rideplatform.admin.dto.AuditDriverRequest;
import com.rideplatform.admin.dto.CreateVehicleRequest;
import com.rideplatform.admin.dto.UpdatePriceRuleRequest;
import com.rideplatform.admin.dto.OpenCityRequest;
import com.rideplatform.common.exception.BusinessException;
import com.rideplatform.user.security.AuthenticatedUser;
import com.rideplatform.map.dto.GeoCityOption;
import com.rideplatform.map.service.AmapService;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.math.BigDecimal;

@Service
public class AdminConfigService {

    private final JdbcTemplate jdbcTemplate;
    private final AmapService amapService;

    public AdminConfigService(JdbcTemplate jdbcTemplate, AmapService amapService) {
        this.jdbcTemplate = jdbcTemplate;
        this.amapService = amapService;
    }

    public List<AdminDriverItem> drivers() {
        return jdbcTemplate.query("""
                SELECT u.id AS user_id,
                       u.display_name,
                       u.phone,
                       city.name AS city_name,
                       dp.audit_status,
                       dp.work_status,
                       dp.service_score,
                       vehicle.plate_no
                FROM driver_profile dp
                JOIN app_user u ON u.id = dp.user_id
                LEFT JOIN service_city city ON city.id = dp.city_id
                LEFT JOIN driver_vehicle_binding binding
                       ON binding.driver_id = dp.id AND binding.active = TRUE
                LEFT JOIN vehicle ON vehicle.id = binding.vehicle_id
                ORDER BY u.id
                """, (rs, rowNum) -> new AdminDriverItem(
                rs.getLong("user_id"),
                rs.getString("display_name"),
                maskPhone(rs.getString("phone")),
                rs.getString("city_name"),
                rs.getString("audit_status"),
                rs.getString("work_status"),
                rs.getBigDecimal("service_score"),
                rs.getString("plate_no")
        ));
    }

    @Transactional
    public void auditDriver(Long userId, AuditDriverRequest request, AuthenticatedUser admin) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM driver_profile WHERE user_id = ?", Integer.class, userId);
        if (count == null || count == 0) {
            throw new BusinessException(HttpStatus.NOT_FOUND, 40450, "司机不存在");
        }

        jdbcTemplate.update("""
                UPDATE driver_profile
                SET audit_status = ?,
                    work_status = CASE WHEN ? = 'REJECTED' THEN 'OFFLINE' ELSE work_status END,
                    updated_at = CURRENT_TIMESTAMP
                WHERE user_id = ?
                """, request.auditStatus(), request.auditStatus(), userId);
        writeAudit(admin.id(), "AUDIT_DRIVER", "DRIVER", userId, request.reason());
    }

    public List<AdminVehicleItem> vehicles() {
        return jdbcTemplate.query("""
                SELECT id, plate_no, model, color, seats, status
                FROM vehicle
                ORDER BY id DESC
                """, (rs, rowNum) -> new AdminVehicleItem(
                rs.getLong("id"),
                rs.getString("plate_no"),
                rs.getString("model"),
                rs.getString("color"),
                rs.getInt("seats"),
                rs.getString("status")
        ));
    }

    @Transactional
    public AdminVehicleItem createVehicle(CreateVehicleRequest request, AuthenticatedUser admin) {
        Integer duplicate = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM vehicle WHERE plate_no = ?", Integer.class, request.plateNo());
        if (duplicate != null && duplicate > 0) {
            throw new BusinessException(HttpStatus.CONFLICT, 40950, "车牌号已经存在");
        }
        jdbcTemplate.update("""
                INSERT INTO vehicle(plate_no, model, color, seats, status)
                VALUES (?, ?, ?, ?, 'ACTIVE')
                """, request.plateNo(), request.model(), request.color(), request.seats());
        Long vehicleId = jdbcTemplate.queryForObject(
                "SELECT id FROM vehicle WHERE plate_no = ?", Long.class, request.plateNo());
        writeAudit(admin.id(), "CREATE_VEHICLE", "VEHICLE", vehicleId, request.plateNo());
        return new AdminVehicleItem(
                vehicleId,
                request.plateNo(),
                request.model(),
                request.color(),
                request.seats(),
                "ACTIVE"
        );
    }

    @Transactional
    public void bindVehicle(Long driverUserId, Long vehicleId, AuthenticatedUser admin) {
        List<Long> driverProfileIds = jdbcTemplate.queryForList(
                "SELECT id FROM driver_profile WHERE user_id = ?",
                Long.class,
                driverUserId
        );
        Long driverProfileId = driverProfileIds.isEmpty() ? null : driverProfileIds.get(0);
        Integer vehicleCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM vehicle WHERE id = ? AND status = 'ACTIVE'", Integer.class, vehicleId);
        if (driverProfileId == null || vehicleCount == null || vehicleCount == 0) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, 40050, "司机或车辆不存在");
        }

        jdbcTemplate.update(
                "UPDATE driver_vehicle_binding SET active = FALSE WHERE driver_id = ?",
                driverProfileId
        );
        jdbcTemplate.update("""
                INSERT INTO driver_vehicle_binding(driver_id, vehicle_id, active)
                VALUES (?, ?, TRUE)
                """, driverProfileId, vehicleId);
        writeAudit(admin.id(), "BIND_VEHICLE", "DRIVER", driverUserId, "绑定车辆 " + vehicleId);
    }

    public List<AdminPriceRuleItem> priceRules() {
        return jdbcTemplate.query("""
                SELECT rule.id, rule.city_id, city.name AS city_name,
                       rule.base_fare, rule.included_km, rule.price_per_km, rule.price_per_minute
                FROM price_rule rule
                JOIN service_city city ON city.id = rule.city_id
                WHERE rule.status = 'ACTIVE'
                ORDER BY rule.id
                """, (rs, rowNum) -> new AdminPriceRuleItem(
                rs.getLong("id"),
                rs.getLong("city_id"),
                rs.getString("city_name"),
                rs.getBigDecimal("base_fare"),
                rs.getBigDecimal("included_km"),
                rs.getBigDecimal("price_per_km"),
                rs.getBigDecimal("price_per_minute")
        ));
    }

    public List<AdminCityItem> cities() {
        return jdbcTemplate.query("""
                SELECT city.id, city.code, city.name, city.status,
                       COALESCE(rule.base_fare, 0) AS base_fare,
                       COALESCE(rule.included_km, 0) AS included_km,
                       COALESCE(rule.price_per_km, 0) AS price_per_km,
                       COALESCE(rule.price_per_minute, 0) AS price_per_minute,
                       (
                           SELECT COUNT(*)
                           FROM driver_profile driver
                           WHERE driver.city_id = city.id AND driver.audit_status = 'APPROVED'
                       ) AS driver_count
                FROM service_city city
                LEFT JOIN price_rule rule
                       ON rule.city_id = city.id AND rule.status = 'ACTIVE'
                ORDER BY city.status DESC, city.sort_order, city.id
                """, (rs, rowNum) -> new AdminCityItem(
                rs.getLong("id"),
                rs.getString("code"),
                rs.getString("name"),
                rs.getString("status"),
                rs.getLong("driver_count"),
                rs.getBigDecimal("base_fare"),
                rs.getBigDecimal("included_km"),
                rs.getBigDecimal("price_per_km"),
                rs.getBigDecimal("price_per_minute")
        ));
    }

    public List<GeoCityOption> searchAvailableCities(String keywords) {
        return amapService.searchCities(keywords);
    }

    @Transactional
    public AdminCityItem openCity(OpenCityRequest request, AuthenticatedUser admin) {
        List<Long> existing = jdbcTemplate.queryForList(
                "SELECT id FROM service_city WHERE code = ? OR name = ?",
                Long.class,
                request.code(),
                request.name()
        );
        if (!existing.isEmpty()) {
            throw new BusinessException(HttpStatus.CONFLICT, 40951, "该城市已经配置");
        }

        Integer maxSort = jdbcTemplate.queryForObject(
                "SELECT COALESCE(MAX(sort_order), 0) FROM service_city", Integer.class);
        jdbcTemplate.update("""
                INSERT INTO service_city(code, name, status, sort_order)
                VALUES (?, ?, 'ACTIVE', ?)
                """, request.code(), request.name(), (maxSort == null ? 0 : maxSort) + 1);
        Long cityId = jdbcTemplate.queryForObject(
                "SELECT id FROM service_city WHERE code = ?", Long.class, request.code());
        jdbcTemplate.update("""
                INSERT INTO price_rule(city_id, base_fare, included_km, price_per_km, price_per_minute, status)
                VALUES (?, ?, ?, ?, ?, 'ACTIVE')
                """, cityId, request.baseFare(), request.includedKm(),
                request.pricePerKm(), request.pricePerMinute());
        writeAudit(
                admin.id(),
                "OPEN_CITY",
                "CITY",
                cityId,
                "开通 " + request.name() + "，行政区代码 " + request.code()
        );
        return cities().stream()
                .filter(city -> city.id().equals(cityId))
                .findFirst()
                .orElseThrow();
    }

    @Transactional
    public void updateCityStatus(Long cityId, String status, AuthenticatedUser admin) {
        Integer cityCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM service_city WHERE id = ?", Integer.class, cityId);
        if (cityCount == null || cityCount == 0) {
            throw new BusinessException(HttpStatus.NOT_FOUND, 40452, "城市不存在");
        }
        if ("INACTIVE".equals(status)) {
            Integer activeOrders = jdbcTemplate.queryForObject("""
                    SELECT COUNT(*)
                    FROM ride_order
                    WHERE city_id = ? AND status IN (
                        'DISPATCHING', 'ACCEPTED', 'PICKUP_ARRIVED', 'IN_TRIP',
                        'DROPOFF_ARRIVED', 'PENDING_PAYMENT'
                    )
                    """, Integer.class, cityId);
            if (activeOrders != null && activeOrders > 0) {
                throw new BusinessException(HttpStatus.CONFLICT, 40952, "该城市仍有未完成订单，不能停用");
            }
        }
        jdbcTemplate.update("UPDATE service_city SET status = ? WHERE id = ?", status, cityId);
        writeAudit(admin.id(), "UPDATE_CITY_STATUS", "CITY", cityId, status);
    }

    @Transactional
    public void updatePriceRule(Long ruleId, UpdatePriceRuleRequest request, AuthenticatedUser admin) {
        int updated = jdbcTemplate.update("""
                UPDATE price_rule
                SET base_fare = ?, included_km = ?, price_per_km = ?, price_per_minute = ?
                WHERE id = ? AND status = 'ACTIVE'
                """, request.baseFare(), request.includedKm(), request.pricePerKm(),
                request.pricePerMinute(), ruleId);
        if (updated == 0) {
            throw new BusinessException(HttpStatus.NOT_FOUND, 40451, "价格规则不存在");
        }
        writeAudit(admin.id(), "UPDATE_PRICE_RULE", "PRICE_RULE", ruleId, "更新城市计价");
    }

    private void writeAudit(Long adminUserId, String action, String type, Long targetId, String reason) {
        jdbcTemplate.update("""
                INSERT INTO admin_audit_log(admin_user_id, action, target_type, target_id, reason)
                VALUES (?, ?, ?, ?, ?)
                """, adminUserId, action, type, targetId, reason);
    }

    private String maskPhone(String phone) {
        if (phone == null || phone.length() < 7) {
            return phone;
        }
        return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 4);
    }
}

