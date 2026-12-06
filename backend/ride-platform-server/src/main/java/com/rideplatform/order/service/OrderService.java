package com.rideplatform.order.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.rideplatform.common.exception.BusinessException;
import com.rideplatform.dispatch.service.DispatchService;
import com.rideplatform.dispatch.dto.PassengerDispatchExplanationResponse;
import com.rideplatform.driver.entity.DriverProfile;
import com.rideplatform.driver.mapper.DriverProfileMapper;
import com.rideplatform.map.dto.RoutePlan;
import com.rideplatform.map.service.AmapService;
import com.rideplatform.order.dto.CityOption;
import com.rideplatform.order.dto.CreateOrderResponse;
import com.rideplatform.order.dto.LocationOption;
import com.rideplatform.order.dto.OrderTimelineEventResponse;
import com.rideplatform.order.dto.OrderTimelineResponse;
import com.rideplatform.order.dto.PlaceRequest;
import com.rideplatform.order.dto.QuoteRequest;
import com.rideplatform.order.dto.QuoteResponse;
import com.rideplatform.order.dto.RateOrderRequest;
import com.rideplatform.order.dto.RateOrderResponse;
import com.rideplatform.order.dto.RecentOrderResponse;
import com.rideplatform.order.entity.OrderEvent;
import com.rideplatform.order.entity.OrderRating;
import com.rideplatform.order.entity.PriceRule;
import com.rideplatform.order.entity.RideOrder;
import com.rideplatform.order.entity.ServiceCity;
import com.rideplatform.order.entity.ServiceLocation;
import com.rideplatform.order.mapper.OrderEventMapper;
import com.rideplatform.order.mapper.OrderRatingMapper;
import com.rideplatform.order.mapper.PriceRuleMapper;
import com.rideplatform.order.mapper.RideOrderMapper;
import com.rideplatform.order.mapper.ServiceCityMapper;
import com.rideplatform.order.mapper.ServiceLocationMapper;
import com.rideplatform.payment.dto.PaymentResponse;
import com.rideplatform.payment.entity.PaymentRecord;
import com.rideplatform.payment.mapper.PaymentRecordMapper;
import com.rideplatform.user.security.AuthenticatedUser;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class OrderService {

    private static final DateTimeFormatter ORDER_TIME_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final ServiceCityMapper cityMapper;
    private final PriceRuleMapper priceRuleMapper;
    private final ServiceLocationMapper locationMapper;
    private final RideOrderMapper orderMapper;
    private final OrderEventMapper orderEventMapper;
    private final OrderRatingMapper orderRatingMapper;
    private final PaymentRecordMapper paymentRecordMapper;
    private final DispatchService dispatchService;
    private final AmapService amapService;
    private final DriverProfileMapper driverProfileMapper;

    public OrderService(
            ServiceCityMapper cityMapper,
            PriceRuleMapper priceRuleMapper,
            ServiceLocationMapper locationMapper,
            RideOrderMapper orderMapper,
            OrderEventMapper orderEventMapper,
            OrderRatingMapper orderRatingMapper,
            PaymentRecordMapper paymentRecordMapper,
            DispatchService dispatchService,
            AmapService amapService,
            DriverProfileMapper driverProfileMapper
    ) {
        this.cityMapper = cityMapper;
        this.priceRuleMapper = priceRuleMapper;
        this.locationMapper = locationMapper;
        this.orderMapper = orderMapper;
        this.orderEventMapper = orderEventMapper;
        this.orderRatingMapper = orderRatingMapper;
        this.paymentRecordMapper = paymentRecordMapper;
        this.dispatchService = dispatchService;
        this.amapService = amapService;
        this.driverProfileMapper = driverProfileMapper;
    }

    public List<CityOption> listCities(String keywords) {
        return cityMapper.findPassengerVisibleCities(
                        keywords == null ? null : keywords.trim())
                .stream()
                .map(city -> new CityOption(city.getId(), city.getCode(), city.getName()))
                .toList();
    }

    public List<LocationOption> listLocations(Long cityId) {
        return locationMapper.selectList(new LambdaQueryWrapper<ServiceLocation>()
                        .eq(ServiceLocation::getCityId, cityId)
                        .eq(ServiceLocation::getStatus, "ACTIVE")
                        .orderByAsc(ServiceLocation::getId))
                .stream()
                .map(location -> new LocationOption(
                        location.getId(),
                        location.getName(),
                        location.getAddress(),
                        location.getLatitude(),
                        location.getLongitude()
                ))
                .toList();
    }

    public QuoteResponse quote(QuoteRequest request) {
        return calculateQuote(request);
    }

    @Transactional
    public CreateOrderResponse createOrder(QuoteRequest request, AuthenticatedUser passenger) {
        QuoteResponse quote = calculateQuote(request);
        LocalDateTime now = LocalDateTime.now();

        RideOrder order = new RideOrder();
        order.setOrderNo(createOrderNo(now));
        order.setPassengerUserId(passenger.id());
        order.setCityId(request.cityId());
        order.setOriginName(request.origin().name());
        order.setOriginLatitude(request.origin().latitude());
        order.setOriginLongitude(request.origin().longitude());
        order.setDestinationName(request.destination().name());
        order.setDestinationLatitude(request.destination().latitude());
        order.setDestinationLongitude(request.destination().longitude());
        order.setDistanceKm(quote.distanceKm());
        order.setDurationMinutes(quote.durationMinutes());
        order.setBaseFare(quote.baseFare());
        order.setDistanceFare(quote.distanceFare());
        order.setTimeFare(quote.timeFare());
        order.setTotalFare(quote.totalFare());
        order.setStatus("DISPATCHING");
        order.setCreatedAt(now);
        order.setUpdatedAt(now);
        orderMapper.insert(order);
        dispatchService.createCandidates(order);

        OrderEvent event = new OrderEvent();
        event.setOrderId(order.getId());
        event.setToStatus("DISPATCHING");
        event.setActorUserId(passenger.id());
        event.setActorRole("PASSENGER");
        event.setReason("乘客创建订单");
        event.setCreatedAt(now);
        orderEventMapper.insert(event);

        return new CreateOrderResponse(
                order.getId(),
                order.getOrderNo(),
                order.getStatus(),
                order.getTotalFare(),
                order.getCreatedAt()
        );
    }

    public List<RecentOrderResponse> listRecentOrders(Long passengerUserId) {
        return orderMapper.selectList(new LambdaQueryWrapper<RideOrder>()
                        .eq(RideOrder::getPassengerUserId, passengerUserId)
                        .orderByDesc(RideOrder::getCreatedAt)
                        .last("LIMIT 10"))
                .stream()
                .map(order -> new RecentOrderResponse(
                        order.getId(),
                        order.getOrderNo(),
                        order.getOriginName(),
                        order.getDestinationName(),
                        order.getTotalFare(),
                        order.getStatus(),
                        order.getCreatedAt(),
                        orderRatingMapper.selectCount(new LambdaQueryWrapper<OrderRating>()
                                .eq(OrderRating::getOrderId, order.getId())) > 0
                ))
                .toList();
    }

    public PassengerDispatchExplanationResponse dispatchExplanation(
            Long orderId,
            AuthenticatedUser passenger
    ) {
        RideOrder order = orderMapper.selectById(orderId);
        if (order == null || !order.getPassengerUserId().equals(passenger.id())) {
            throw new BusinessException(HttpStatus.NOT_FOUND, 40422, "订单不存在");
        }
        return dispatchService.explain(order);
    }

    public OrderTimelineResponse timeline(Long orderId, AuthenticatedUser passenger) {
        RideOrder order = orderMapper.selectById(orderId);
        if (order == null || !order.getPassengerUserId().equals(passenger.id())) {
            throw new BusinessException(HttpStatus.NOT_FOUND, 40423, "订单不存在");
        }
        List<OrderTimelineEventResponse> events = orderEventMapper.selectList(
                        new LambdaQueryWrapper<OrderEvent>()
                                .eq(OrderEvent::getOrderId, orderId)
                                .orderByAsc(OrderEvent::getCreatedAt)
                                .orderByAsc(OrderEvent::getId))
                .stream()
                .map(event -> new OrderTimelineEventResponse(
                        event.getFromStatus(),
                        event.getToStatus(),
                        event.getActorRole(),
                        event.getReason(),
                        event.getCreatedAt()
                ))
                .toList();
        return new OrderTimelineResponse(order.getId(), order.getOrderNo(), order.getStatus(), events);
    }

    @Transactional
    public RateOrderResponse rateOrder(
            Long orderId,
            RateOrderRequest request,
            AuthenticatedUser passenger
    ) {
        RideOrder order = orderMapper.selectById(orderId);
        if (order == null || !order.getPassengerUserId().equals(passenger.id())) {
            throw new BusinessException(HttpStatus.NOT_FOUND, 40424, "订单不存在");
        }
        if (!"COMPLETED".equals(order.getStatus())) {
            throw new BusinessException(HttpStatus.CONFLICT, 40925, "只有已完成订单可以评价");
        }
        OrderRating existing = orderRatingMapper.selectOne(new LambdaQueryWrapper<OrderRating>()
                .eq(OrderRating::getOrderId, orderId)
                .last("LIMIT 1"));
        if (existing != null) {
            throw new BusinessException(HttpStatus.CONFLICT, 40926, "该订单已经评价过");
        }
        if (order.getDriverUserId() == null) {
            throw new BusinessException(HttpStatus.CONFLICT, 40927, "该订单没有关联司机");
        }

        LocalDateTime now = LocalDateTime.now();
        OrderRating orderRating = new OrderRating();
        orderRating.setOrderId(orderId);
        orderRating.setPassengerUserId(passenger.id());
        orderRating.setDriverUserId(order.getDriverUserId());
        orderRating.setRating(request.rating());
        orderRating.setComment(request.comment() == null ? "" : request.comment().trim());
        orderRating.setCreatedAt(now);
        orderRatingMapper.insert(orderRating);

        DriverProfile profile = driverProfileMapper.selectOne(new LambdaQueryWrapper<DriverProfile>()
                .eq(DriverProfile::getUserId, order.getDriverUserId())
                .last("LIMIT 1"));
        if (profile != null) {
            List<OrderRating> ratings = orderRatingMapper.selectList(
                    new LambdaQueryWrapper<OrderRating>()
                            .eq(OrderRating::getDriverUserId, order.getDriverUserId()));
            BigDecimal average = BigDecimal.valueOf(
                            ratings.stream().mapToInt(OrderRating::getRating).average().orElse(request.rating()))
                    .setScale(2, RoundingMode.HALF_UP);
            profile.setRating(average);
            profile.setServiceScore(average.multiply(BigDecimal.valueOf(20))
                    .min(BigDecimal.valueOf(100))
                    .setScale(2, RoundingMode.HALF_UP));
            profile.setUpdatedAt(now);
            driverProfileMapper.updateById(profile);
        }

        return new RateOrderResponse(
                orderId,
                request.rating(),
                profile == null ? BigDecimal.valueOf(request.rating()) : profile.getRating(),
                profile == null ? BigDecimal.valueOf(request.rating() * 20) : profile.getServiceScore(),
                now
        );
    }

    @Transactional
    public RecentOrderResponse cancelOrder(Long orderId, String reason, AuthenticatedUser passenger) {
        RideOrder order = orderMapper.selectById(orderId);
        if (order == null || !order.getPassengerUserId().equals(passenger.id())) {
            throw new BusinessException(HttpStatus.NOT_FOUND, 40421, "订单不存在");
        }
        if (!"DISPATCHING".equals(order.getStatus())) {
            throw new BusinessException(HttpStatus.CONFLICT, 40923, "司机接单后不能自助取消，请联系管理员");
        }

        LocalDateTime now = LocalDateTime.now();
        int updated = orderMapper.update(null, new LambdaUpdateWrapper<RideOrder>()
                .eq(RideOrder::getId, orderId)
                .eq(RideOrder::getStatus, "DISPATCHING")
                .set(RideOrder::getStatus, "CANCELED")
                .set(RideOrder::getUpdatedAt, now));
        if (updated == 0) {
            throw new BusinessException(HttpStatus.CONFLICT, 40924, "订单状态已变化，请刷新后重试");
        }
        appendOrderEvent(order, "DISPATCHING", "CANCELED", passenger, reason, now);
        return new RecentOrderResponse(
                order.getId(),
                order.getOrderNo(),
                order.getOriginName(),
                order.getDestinationName(),
                order.getTotalFare(),
                "CANCELED",
                order.getCreatedAt(),
                false
        );
    }

    @Transactional
    public PaymentResponse payOrder(Long orderId, String paymentMethod, AuthenticatedUser passenger) {
        RideOrder order = orderMapper.selectById(orderId);
        if (order == null || !order.getPassengerUserId().equals(passenger.id())) {
            throw new BusinessException(HttpStatus.NOT_FOUND, 40420, "订单不存在");
        }

        PaymentRecord existingPayment = paymentRecordMapper.selectOne(new LambdaQueryWrapper<PaymentRecord>()
                .eq(PaymentRecord::getOrderId, orderId)
                .last("LIMIT 1"));
        if ("COMPLETED".equals(order.getStatus()) && existingPayment != null) {
            return toPaymentResponse(existingPayment, order.getStatus());
        }
        if (!"PENDING_PAYMENT".equals(order.getStatus())) {
            throw new BusinessException(HttpStatus.CONFLICT, 40920, "当前订单状态不能支付");
        }

        LocalDateTime now = LocalDateTime.now();
        int updatedToPaid = orderMapper.update(null, new LambdaUpdateWrapper<RideOrder>()
                .eq(RideOrder::getId, orderId)
                .eq(RideOrder::getStatus, "PENDING_PAYMENT")
                .set(RideOrder::getStatus, "PAID")
                .set(RideOrder::getUpdatedAt, now));
        if (updatedToPaid == 0) {
            RideOrder refreshed = orderMapper.selectById(orderId);
            PaymentRecord concurrentPayment = paymentRecordMapper.selectOne(
                    new LambdaQueryWrapper<PaymentRecord>()
                            .eq(PaymentRecord::getOrderId, orderId)
                            .last("LIMIT 1"));
            if (refreshed != null && "COMPLETED".equals(refreshed.getStatus())
                    && concurrentPayment != null) {
                return toPaymentResponse(concurrentPayment, refreshed.getStatus());
            }
            throw new BusinessException(HttpStatus.CONFLICT, 40921, "支付状态已变化，请刷新后重试");
        }

        PaymentRecord payment = new PaymentRecord();
        payment.setPaymentNo(createPaymentNo(now));
        payment.setOrderId(orderId);
        payment.setPassengerUserId(passenger.id());
        payment.setAmount(order.getTotalFare());
        payment.setPaymentMethod(paymentMethod);
        payment.setStatus("SUCCESS");
        payment.setPaidAt(now);
        paymentRecordMapper.insert(payment);

        appendOrderEvent(order, "PENDING_PAYMENT", "PAID", passenger, "乘客模拟支付成功", now);

        int updatedToCompleted = orderMapper.update(null, new LambdaUpdateWrapper<RideOrder>()
                .eq(RideOrder::getId, orderId)
                .eq(RideOrder::getStatus, "PAID")
                .set(RideOrder::getStatus, "COMPLETED")
                .set(RideOrder::getUpdatedAt, now));
        if (updatedToCompleted == 0) {
            throw new BusinessException(HttpStatus.CONFLICT, 40922, "订单完成状态更新失败");
        }

        appendOrderEvent(order, "PAID", "COMPLETED", passenger, "订单支付并完成", now);
        return toPaymentResponse(payment, "COMPLETED");
    }

    private QuoteResponse calculateQuote(QuoteRequest request) {
        CityAndRule data = getCityAndRule(request.cityId());
        RoutePlan routePlan = amapService.route(request.origin(), request.destination());
        BigDecimal distance = routePlan == null
                ? calculateDistanceKm(request.origin(), request.destination())
                : routePlan.distanceKm();
        int durationMinutes = routePlan == null
                ? Math.max(5, (int) Math.ceil(distance.doubleValue() / 25 * 60 + 4))
                : routePlan.durationMinutes();
        BigDecimal chargeableDistance = distance.subtract(data.rule().getIncludedKm()).max(BigDecimal.ZERO);
        BigDecimal distanceFare = chargeableDistance.multiply(data.rule().getPricePerKm());
        BigDecimal timeFare = BigDecimal.valueOf(durationMinutes).multiply(data.rule().getPricePerMinute());
        BigDecimal total = data.rule().getBaseFare().add(distanceFare).add(timeFare);

        return new QuoteResponse(
                data.city().getId(),
                data.city().getName(),
                money(distance),
                durationMinutes,
                money(data.rule().getBaseFare()),
                money(distanceFare),
                money(timeFare),
                money(total),
                routePlan == null ? "LOCAL_FALLBACK" : routePlan.provider(),
                routePlan == null ? java.util.List.of() : routePlan.polyline()
        );
    }

    private CityAndRule getCityAndRule(Long cityId) {
        ServiceCity city = cityMapper.selectById(cityId);
        if (city == null || !"ACTIVE".equals(city.getStatus())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, 40010, "该城市暂未开通服务");
        }

        PriceRule rule = priceRuleMapper.selectOne(new LambdaQueryWrapper<PriceRule>()
                .eq(PriceRule::getCityId, cityId)
                .eq(PriceRule::getStatus, "ACTIVE")
                .orderByDesc(PriceRule::getEffectiveFrom)
                .last("LIMIT 1"));
        if (rule == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, 40011, "该城市尚未配置计价规则");
        }
        return new CityAndRule(city, rule);
    }

    private BigDecimal calculateDistanceKm(PlaceRequest origin, PlaceRequest destination) {
        double earthRadiusKm = 6371.0088;
        double lat1 = Math.toRadians(origin.latitude().doubleValue());
        double lat2 = Math.toRadians(destination.latitude().doubleValue());
        double deltaLat = lat2 - lat1;
        double deltaLng = Math.toRadians(destination.longitude().doubleValue() - origin.longitude().doubleValue());
        double a = Math.sin(deltaLat / 2) * Math.sin(deltaLat / 2)
                + Math.cos(lat1) * Math.cos(lat2)
                * Math.sin(deltaLng / 2) * Math.sin(deltaLng / 2);
        return BigDecimal.valueOf(earthRadiusKm * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a)));
    }

    private BigDecimal money(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    private String createOrderNo(LocalDateTime now) {
        return "RP" + ORDER_TIME_FORMAT.format(now) + ThreadLocalRandom.current().nextInt(1000, 10000);
    }

    private String createPaymentNo(LocalDateTime now) {
        return "PAY" + ORDER_TIME_FORMAT.format(now) + ThreadLocalRandom.current().nextInt(1000, 10000);
    }

    private PaymentResponse toPaymentResponse(PaymentRecord payment, String orderStatus) {
        return new PaymentResponse(
                payment.getOrderId(),
                payment.getPaymentNo(),
                payment.getAmount(),
                payment.getPaymentMethod(),
                orderStatus,
                payment.getPaidAt()
        );
    }

    private void appendOrderEvent(
            RideOrder order,
            String fromStatus,
            String toStatus,
            AuthenticatedUser actor,
            String reason,
            LocalDateTime occurredAt
    ) {
        OrderEvent event = new OrderEvent();
        event.setOrderId(order.getId());
        event.setFromStatus(fromStatus);
        event.setToStatus(toStatus);
        event.setActorUserId(actor.id());
        event.setActorRole("PASSENGER");
        event.setReason(reason);
        event.setCreatedAt(occurredAt);
        orderEventMapper.insert(event);
    }

    private record CityAndRule(ServiceCity city, PriceRule rule) {
    }
}

