package com.rideplatform.dispatch.service;

import com.rideplatform.dispatch.dto.DispatchFactorWeight;
import com.rideplatform.dispatch.dto.PassengerDispatchCandidate;
import com.rideplatform.dispatch.dto.PassengerDispatchExplanationResponse;
import com.rideplatform.order.entity.RideOrder;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

@Service
public class DispatchService {

    private final JdbcTemplate jdbcTemplate;

    public DispatchService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void createCandidates(RideOrder order) {
        List<Map<String, Object>> driverRows = jdbcTemplate.queryForList("""
                SELECT u.id AS user_id,
                       u.display_name,
                       v.plate_no,
                       dl.latitude,
                       dl.longitude,
                       dp.work_status,
                       dp.service_score,
                       (
                           SELECT COUNT(*)
                           FROM ride_order active_order
                           WHERE active_order.driver_user_id = u.id
                             AND active_order.status IN (
                                 'ACCEPTED', 'PICKUP_ARRIVED', 'IN_TRIP', 'DROPOFF_ARRIVED', 'PENDING_PAYMENT'
                             )
                       ) AS current_load
                FROM driver_profile dp
                JOIN app_user u ON u.id = dp.user_id
                JOIN driver_vehicle_binding b ON b.driver_id = dp.id AND b.active = TRUE
                JOIN vehicle v ON v.id = b.vehicle_id AND v.status = 'ACTIVE'
                JOIN driver_location dl ON dl.driver_user_id = u.id
                WHERE dp.city_id = ?
                  AND dp.audit_status = 'APPROVED'
                """, order.getCityId());

        List<Candidate> candidates = new ArrayList<>();
        for (Map<String, Object> row : driverRows) {
            long driverUserId = ((Number) row.get("user_id")).longValue();
            double latitude = ((Number) row.get("latitude")).doubleValue();
            double longitude = ((Number) row.get("longitude")).doubleValue();
            double distance = distanceKm(
                    order.getOriginLatitude().doubleValue(),
                    order.getOriginLongitude().doubleValue(),
                    latitude,
                    longitude
            );
            int etaMinutes = Math.max(1, (int) Math.ceil(distance / 28 * 60 + 2));
            int currentLoad = ((Number) row.get("current_load")).intValue();
            BigDecimal serviceScore = (BigDecimal) row.get("service_score");
            boolean available = "ONLINE".equals(row.get("work_status")) && currentLoad == 0;
            boolean vehicleMatch = true;

            BigDecimal etaScore = BigDecimal.valueOf(Math.max(0, 100 - etaMinutes * 3.2));
            BigDecimal loadScore = BigDecimal.valueOf(Math.max(0, 100 - currentLoad * 35));
            BigDecimal vehicleScore = BigDecimal.valueOf(vehicleMatch ? 100 : 0);
            BigDecimal total = etaScore.multiply(new BigDecimal("0.45"))
                    .add(loadScore.multiply(new BigDecimal("0.20")))
                    .add(serviceScore.multiply(new BigDecimal("0.20")))
                    .add(vehicleScore.multiply(new BigDecimal("0.15")))
                    .setScale(2, RoundingMode.HALF_UP);

            candidates.add(new Candidate(
                    driverUserId,
                    String.valueOf(row.get("display_name")),
                    String.valueOf(row.get("plate_no")),
                    etaMinutes,
                    currentLoad,
                    serviceScore,
                    vehicleScore,
                    total,
                    available
            ));
        }

        candidates.sort(Comparator.comparing(Candidate::totalScore).reversed());
        Long recommendedDriverId = candidates.stream()
                .filter(Candidate::available)
                .map(Candidate::driverUserId)
                .findFirst()
                .orElse(null);

        for (Candidate candidate : candidates) {
            jdbcTemplate.update("""
                    INSERT INTO dispatch_candidate(
                        order_id, driver_user_id, driver_name, vehicle_plate, eta_minutes,
                        current_load, service_score, vehicle_match_score, total_score,
                        available, is_recommended, is_selected
                    ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, FALSE)
                    """,
                    order.getId(),
                    candidate.driverUserId(),
                    candidate.driverName(),
                    candidate.plateNo(),
                    candidate.etaMinutes(),
                    candidate.currentLoad(),
                    candidate.serviceScore(),
                    candidate.vehicleMatchScore(),
                    candidate.totalScore(),
                    candidate.available(),
                    candidate.driverUserId().equals(recommendedDriverId)
            );
        }
    }

    public void markSelected(Long orderId, Long driverUserId) {
        jdbcTemplate.update("UPDATE dispatch_candidate SET is_selected = FALSE WHERE order_id = ?", orderId);
        jdbcTemplate.update(
                "UPDATE dispatch_candidate SET is_selected = TRUE WHERE order_id = ? AND driver_user_id = ?",
                orderId,
                driverUserId
        );
    }

    public PassengerDispatchExplanationResponse explain(RideOrder order) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("""
                SELECT driver_user_id, driver_name, vehicle_plate, eta_minutes,
                       current_load, service_score, vehicle_match_score, total_score,
                       available, is_recommended, is_selected
                FROM dispatch_candidate
                WHERE order_id = ?
                ORDER BY total_score DESC, id
                """, order.getId());

        List<PassengerDispatchCandidate> candidates = new ArrayList<>();
        int rank = 1;
        PassengerDispatchCandidate recommended = null;
        PassengerDispatchCandidate selected = null;
        for (Map<String, Object> row : rows) {
            int etaMinutes = ((Number) row.get("eta_minutes")).intValue();
            int currentLoad = ((Number) row.get("current_load")).intValue();
            BigDecimal serviceScore = (BigDecimal) row.get("service_score");
            BigDecimal vehicleMatchScore = (BigDecimal) row.get("vehicle_match_score");
            BigDecimal etaScore = BigDecimal.valueOf(Math.max(0, 100 - etaMinutes * 3.2))
                    .setScale(2, RoundingMode.HALF_UP);
            BigDecimal loadScore = BigDecimal.valueOf(Math.max(0, 100 - currentLoad * 35))
                    .setScale(2, RoundingMode.HALF_UP);
            boolean available = toBoolean(row.get("available"));
            boolean isRecommended = toBoolean(row.get("is_recommended"));
            boolean isSelected = toBoolean(row.get("is_selected"));
            List<String> reasons = buildReasons(
                    etaMinutes,
                    currentLoad,
                    serviceScore,
                    vehicleMatchScore,
                    available,
                    isRecommended
            );
            String conclusion = isSelected
                    ? "已实际接单"
                    : isRecommended
                    ? "系统首选推荐"
                    : available ? "进入备选队列" : "当前不可接单，仅参与排序解释";
            PassengerDispatchCandidate candidate = new PassengerDispatchCandidate(
                    rank++,
                    ((Number) row.get("driver_user_id")).longValue(),
                    String.valueOf(row.get("driver_name")),
                    String.valueOf(row.get("vehicle_plate")),
                    etaMinutes,
                    currentLoad,
                    etaScore,
                    loadScore,
                    serviceScore,
                    vehicleMatchScore,
                    (BigDecimal) row.get("total_score"),
                    available,
                    isRecommended,
                    isSelected,
                    reasons,
                    conclusion
            );
            candidates.add(candidate);
            if (isRecommended) {
                recommended = candidate;
            }
            if (isSelected) {
                selected = candidate;
            }
        }

        String decisionSummary;
        if (selected != null) {
            String relation = selected.recommended()
                    ? "与系统首选推荐一致"
                    : "实际接单顺序优先于推荐结果";
            decisionSummary = "%s（%s）已接单：综合得分 %s，排名第 %d，%s。"
                    .formatted(
                            selected.driverName(),
                            selected.vehiclePlate(),
                            selected.totalScore().stripTrailingZeros().toPlainString(),
                            selected.rank(),
                            relation
                    );
        } else if (recommended != null) {
            decisionSummary = "系统已比较 %d 位候选司机，当前首选为 %s：接驾 %d 分钟，综合得分 %s。订单仍在等待司机实际接单。"
                    .formatted(
                            candidates.size(),
                            recommended.driverName(),
                            recommended.etaMinutes(),
                            recommended.totalScore().stripTrailingZeros().toPlainString()
                    );
        } else {
            decisionSummary = "当前没有符合条件的候选司机，系统会继续等待可用司机。";
        }

        return new PassengerDispatchExplanationResponse(
                order.getId(),
                order.getOrderNo(),
                order.getStatus(),
                decisionSummary,
                selected == null ? null : selected.driverName(),
                selected == null ? null : selected.vehiclePlate(),
                List.of(
                        new DispatchFactorWeight("ETA", "接驾时长", 45, "预计到达越快，得分越高"),
                        new DispatchFactorWeight("LOAD", "当前负载", 20, "无进行中订单的司机优先"),
                        new DispatchFactorWeight("SERVICE", "服务分", 20, "历史服务水平越高越优先"),
                        new DispatchFactorWeight("VEHICLE", "车辆匹配", 15, "车辆与订单可用状态匹配")
                ),
                candidates
        );
    }

    private List<String> buildReasons(
            int etaMinutes,
            int currentLoad,
            BigDecimal serviceScore,
            BigDecimal vehicleMatchScore,
            boolean available,
            boolean recommended
    ) {
        List<String> reasons = new ArrayList<>();
        if (etaMinutes <= 4) {
            reasons.add("接驾仅 " + etaMinutes + " 分钟");
        } else if (etaMinutes <= 8) {
            reasons.add("接驾距离适中，预计 " + etaMinutes + " 分钟");
        } else {
            reasons.add("接驾时间较长，为 " + etaMinutes + " 分钟");
        }
        reasons.add(currentLoad == 0
                ? "当前无进行中订单"
                : "当前有 " + currentLoad + " 个进行中订单，负载得分下降");
        if (serviceScore.compareTo(new BigDecimal("90")) >= 0) {
            reasons.add("服务分 " + serviceScore.stripTrailingZeros().toPlainString());
        }
        if (vehicleMatchScore.compareTo(new BigDecimal("100")) >= 0) {
            reasons.add("车辆匹配");
        }
        if (!available) {
            reasons.add("当前离线或忙碌，不能进入首选");
        } else if (recommended) {
            reasons.add("四项加权后排名第一");
        }
        return reasons;
    }

    private boolean toBoolean(Object value) {
        if (value instanceof Boolean booleanValue) {
            return booleanValue;
        }
        if (value instanceof Number numberValue) {
            return numberValue.intValue() != 0;
        }
        return value != null && "true".equalsIgnoreCase(value.toString());
    }

    private double distanceKm(double lat1, double lng1, double lat2, double lng2) {
        double earthRadiusKm = 6371.0088;
        double radLat1 = Math.toRadians(lat1);
        double radLat2 = Math.toRadians(lat2);
        double deltaLat = radLat2 - radLat1;
        double deltaLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(deltaLat / 2) * Math.sin(deltaLat / 2)
                + Math.cos(radLat1) * Math.cos(radLat2)
                * Math.sin(deltaLng / 2) * Math.sin(deltaLng / 2);
        return earthRadiusKm * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    private record Candidate(
            Long driverUserId,
            String driverName,
            String plateNo,
            int etaMinutes,
            int currentLoad,
            BigDecimal serviceScore,
            BigDecimal vehicleMatchScore,
            BigDecimal totalScore,
            boolean available
    ) {
    }
}

