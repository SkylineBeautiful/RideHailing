package com.rideplatform.admin.service;

import com.rideplatform.admin.dto.AdminDispatchCandidate;
import com.rideplatform.admin.dto.AdminOrderDetail;
import com.rideplatform.admin.dto.AdminOrderEvent;
import com.rideplatform.admin.dto.AdminOrderSummary;
import com.rideplatform.admin.dto.AdminOverviewResponse;
import com.rideplatform.admin.dto.AdminPaymentInfo;
import com.rideplatform.admin.dto.AdminRatingInfo;
import com.rideplatform.admin.dto.AdminRefundInfo;
import com.rideplatform.admin.dto.RefundOrderRequest;
import com.rideplatform.admin.dto.RefundOrderResponse;
import com.rideplatform.common.exception.BusinessException;
import com.rideplatform.safety.dto.SafetyEventResponse;
import com.rideplatform.safety.service.SafetyService;
import com.rideplatform.user.security.AuthenticatedUser;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class AdminOrderService {

    private static final Set<String> ALLOWED_STATUSES = Set.of(
            "DISPATCHING", "ACCEPTED", "PICKUP_ARRIVED", "IN_TRIP",
            "DROPOFF_ARRIVED", "PENDING_PAYMENT", "PAID", "COMPLETED", "CANCELED", "REFUNDED"
    );
    private static final DateTimeFormatter REFUND_TIME_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private static final String ORDER_QUERY = """
            SELECT o.id,
                   o.order_no,
                   passenger.display_name AS passenger_name,
                   driver.display_name AS driver_name,
                   vehicle.plate_no AS driver_plate,
                   o.origin_name,
                   o.destination_name,
                   o.distance_km,
                   o.total_fare,
                   o.status,
                   o.created_at
            FROM ride_order o
            JOIN app_user passenger ON passenger.id = o.passenger_user_id
            LEFT JOIN app_user driver ON driver.id = o.driver_user_id
            LEFT JOIN driver_profile driver_profile ON driver_profile.user_id = o.driver_user_id
            LEFT JOIN driver_vehicle_binding binding
                   ON binding.driver_id = driver_profile.id AND binding.active = TRUE
            LEFT JOIN vehicle vehicle ON vehicle.id = binding.vehicle_id
            """;

    private final JdbcTemplate jdbcTemplate;
    private final SafetyService safetyService;

    public AdminOrderService(JdbcTemplate jdbcTemplate, SafetyService safetyService) {
        this.jdbcTemplate = jdbcTemplate;
        this.safetyService = safetyService;
    }

    public AdminOverviewResponse overview() {
        return jdbcTemplate.queryForObject("""
                SELECT COUNT(*) AS total_orders,
                       SUM(CASE WHEN status = 'DISPATCHING' THEN 1 ELSE 0 END) AS dispatching_orders,
                       SUM(CASE WHEN status IN (
                           'ACCEPTED', 'PICKUP_ARRIVED', 'IN_TRIP', 'DROPOFF_ARRIVED', 'PENDING_PAYMENT'
                       ) THEN 1 ELSE 0 END) AS active_orders,
                       SUM(CASE WHEN status = 'COMPLETED' THEN 1 ELSE 0 END) AS completed_orders,
                       (
                           SELECT COUNT(*)
                           FROM driver_profile
                           WHERE audit_status = 'APPROVED' AND work_status = 'ONLINE'
                       ) AS online_drivers,
                       (
                           SELECT COUNT(*)
                           FROM safety_event
                           WHERE status = 'OPEN'
                       ) AS open_safety_events,
                       COALESCE(SUM(CASE WHEN status = 'COMPLETED' THEN total_fare ELSE 0 END), 0) AS completed_revenue
                FROM ride_order
                """, (rs, rowNum) -> new AdminOverviewResponse(
                rs.getLong("total_orders"),
                rs.getLong("dispatching_orders"),
                rs.getLong("active_orders"),
                rs.getLong("completed_orders"),
                rs.getLong("online_drivers"),
                rs.getLong("open_safety_events"),
                rs.getBigDecimal("completed_revenue")
        ));
    }

    public List<AdminOrderSummary> listOrders(String status) {
        if (status == null || status.isBlank() || "ALL".equals(status)) {
            return jdbcTemplate.query(
                    ORDER_QUERY + " ORDER BY o.created_at DESC LIMIT 100",
                    this::mapOrder
            );
        }
        if (!ALLOWED_STATUSES.contains(status)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, 40030, "订单状态筛选值不合法");
        }
        return jdbcTemplate.query(
                ORDER_QUERY + " WHERE o.status = ? ORDER BY o.created_at DESC LIMIT 100",
                this::mapOrder,
                status
        );
    }

    public byte[] exportOrdersCsv() {
        List<AdminOrderSummary> orders = listOrders("ALL");
        StringBuilder csv = new StringBuilder("\uFEFF");
        csv.append("订单号,乘客,司机,车牌,起点,终点,距离(km),金额(元),状态,创建时间\n");
        for (AdminOrderSummary order : orders) {
            csv.append(csvCell(order.orderNo())).append(',')
                    .append(csvCell(order.passengerName())).append(',')
                    .append(csvCell(order.driverName())).append(',')
                    .append(csvCell(order.driverPlate())).append(',')
                    .append(csvCell(order.originName())).append(',')
                    .append(csvCell(order.destinationName())).append(',')
                    .append(order.distanceKm() == null ? "" : order.distanceKm().toPlainString()).append(',')
                    .append(order.totalFare() == null ? "" : order.totalFare().toPlainString()).append(',')
                    .append(csvCell(order.status())).append(',')
                    .append(order.createdAt() == null ? "" : order.createdAt())
                    .append('\n');
        }
        return csv.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
    }

    public AdminOrderDetail detail(Long orderId) {
        List<AdminOrderSummary> orders = jdbcTemplate.query(
                ORDER_QUERY + " WHERE o.id = ?",
                this::mapOrder,
                orderId
        );
        if (orders.isEmpty()) {
            throw new BusinessException(HttpStatus.NOT_FOUND, 40430, "订单不存在");
        }

        List<AdminOrderEvent> events = jdbcTemplate.query("""
                SELECT from_status, to_status, actor_role, reason, created_at
                FROM order_event
                WHERE order_id = ?
                ORDER BY created_at, id
                """, (rs, rowNum) -> new AdminOrderEvent(
                rs.getString("from_status"),
                rs.getString("to_status"),
                rs.getString("actor_role"),
                rs.getString("reason"),
                toLocalDateTime(rs, "created_at")
        ), orderId);
        List<AdminRefundInfo> refunds = jdbcTemplate.query("""
                SELECT refund_no, amount, reason, status, refunded_at
                FROM refund_record
                WHERE order_id = ?
                ORDER BY refunded_at DESC
                LIMIT 1
                """, (rs, rowNum) -> new AdminRefundInfo(
                rs.getString("refund_no"),
                rs.getBigDecimal("amount"),
                rs.getString("reason"),
                rs.getString("status"),
                toLocalDateTime(rs, "refunded_at")
        ), orderId);

        List<AdminDispatchCandidate> candidates = jdbcTemplate.query("""
                SELECT driver_name, vehicle_plate, eta_minutes, current_load,
                       service_score, vehicle_match_score, total_score,
                       available, is_recommended, is_selected
                FROM dispatch_candidate
                WHERE order_id = ?
                ORDER BY total_score DESC, id
                """, (rs, rowNum) -> new AdminDispatchCandidate(
                rs.getString("driver_name"),
                rs.getString("vehicle_plate"),
                rs.getInt("eta_minutes"),
                rs.getInt("current_load"),
                rs.getBigDecimal("service_score"),
                rs.getBigDecimal("vehicle_match_score"),
                rs.getBigDecimal("total_score"),
                rs.getBoolean("available"),
                rs.getBoolean("is_recommended"),
                rs.getBoolean("is_selected")
        ), orderId);

        List<AdminPaymentInfo> payments = jdbcTemplate.query("""
                SELECT payment_no, amount, payment_method, status, paid_at
                FROM payment_record
                WHERE order_id = ?
                ORDER BY paid_at DESC
                LIMIT 1
                """, (rs, rowNum) -> new AdminPaymentInfo(
                rs.getString("payment_no"),
                rs.getBigDecimal("amount"),
                rs.getString("payment_method"),
                rs.getString("status"),
                toLocalDateTime(rs, "paid_at")
        ), orderId);

        List<AdminRatingInfo> ratings = jdbcTemplate.query("""
                SELECT rating, comment, created_at
                FROM order_rating
                WHERE order_id = ?
                LIMIT 1
                """, (rs, rowNum) -> new AdminRatingInfo(
                rs.getInt("rating"),
                rs.getString("comment"),
                toLocalDateTime(rs, "created_at")
        ), orderId);

        List<SafetyEventResponse> safetyEvents = safetyService.listByOrder(orderId);

        return new AdminOrderDetail(
                orders.get(0),
                events,
                candidates,
                safetyEvents,
                payments.isEmpty() ? null : payments.get(0),
                refunds.isEmpty() ? null : refunds.get(0),
                ratings.isEmpty() ? null : ratings.get(0)
        );
    }

    @Transactional
    public RefundOrderResponse refund(
            Long orderId,
            RefundOrderRequest request,
            AuthenticatedUser admin
    ) {
        List<AdminOrderSummary> orders = jdbcTemplate.query(
                ORDER_QUERY + " WHERE o.id = ?",
                this::mapOrder,
                orderId
        );
        if (orders.isEmpty()) {
            throw new BusinessException(HttpStatus.NOT_FOUND, 40431, "订单不存在");
        }
        AdminOrderSummary order = orders.get(0);

        List<AdminRefundInfo> existingRefunds = jdbcTemplate.query("""
                SELECT refund_no, amount, reason, status, refunded_at
                FROM refund_record
                WHERE order_id = ?
                LIMIT 1
                """, (rs, rowNum) -> new AdminRefundInfo(
                rs.getString("refund_no"),
                rs.getBigDecimal("amount"),
                rs.getString("reason"),
                rs.getString("status"),
                toLocalDateTime(rs, "refunded_at")
        ), orderId);
        if (!existingRefunds.isEmpty()) {
            AdminRefundInfo refund = existingRefunds.get(0);
            return new RefundOrderResponse(
                    orderId,
                    refund.refundNo(),
                    refund.amount(),
                    "REFUNDED",
                    refund.reason(),
                    refund.refundedAt()
            );
        }
        if (!"COMPLETED".equals(order.status())) {
            throw new BusinessException(HttpStatus.CONFLICT, 40940, "只有已完成订单可以退款");
        }

        LocalDateTime now = LocalDateTime.now();
        String refundNo = "REF" + REFUND_TIME_FORMAT.format(now)
                + ThreadLocalRandom.current().nextInt(1000, 10000);
        jdbcTemplate.update("""
                INSERT INTO refund_record(refund_no, order_id, admin_user_id, amount, reason, status, refunded_at)
                VALUES (?, ?, ?, ?, ?, 'SUCCESS', ?)
                """, refundNo, orderId, admin.id(), order.totalFare(), request.reason(), Timestamp.valueOf(now));
        jdbcTemplate.update(
                "UPDATE ride_order SET status = 'REFUNDED', updated_at = ? WHERE id = ?",
                Timestamp.valueOf(now),
                orderId
        );
        jdbcTemplate.update("""
                INSERT INTO order_event(order_id, from_status, to_status, actor_user_id, actor_role, reason, created_at)
                VALUES (?, 'COMPLETED', 'REFUNDED', ?, 'ADMIN', ?, ?)
                """, orderId, admin.id(), request.reason(), Timestamp.valueOf(now));

        return new RefundOrderResponse(
                orderId,
                refundNo,
                order.totalFare(),
                "REFUNDED",
                request.reason(),
                now
        );
    }

    private AdminOrderSummary mapOrder(ResultSet rs, int rowNum) throws SQLException {
        return new AdminOrderSummary(
                rs.getLong("id"),
                rs.getString("order_no"),
                rs.getString("passenger_name"),
                rs.getString("driver_name"),
                rs.getString("driver_plate"),
                rs.getString("origin_name"),
                rs.getString("destination_name"),
                rs.getBigDecimal("distance_km"),
                rs.getBigDecimal("total_fare"),
                rs.getString("status"),
                toLocalDateTime(rs, "created_at")
        );
    }

    private LocalDateTime toLocalDateTime(ResultSet rs, String column) throws SQLException {
        Timestamp timestamp = rs.getTimestamp(column);
        return timestamp == null ? null : timestamp.toLocalDateTime();
    }

    private String csvCell(String value) {
        if (value == null) {
            return "";
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}

