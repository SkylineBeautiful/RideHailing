package com.rideplatform.system;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.hamcrest.Matchers.containsString;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:ride-platform-test;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.sql.init.mode=always"
})
@AutoConfigureMockMvc
@Transactional
class ApplicationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void healthEndpointIsPublic() throws Exception {
        mockMvc.perform(get("/api/system/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.status").value("UP"));
    }

    @Test
    void passengerCanLoginAndOpenOwnWorkspace() throws Exception {
        String response = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"phone":"13800000001","password":"123456"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.user.roles[0]").value("PASSENGER"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        JsonNode token = objectMapper.readTree(response).path("data").path("token");
        mockMvc.perform(get("/api/passenger/workspace")
                        .header("Authorization", "Bearer " + token.asText()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role").value("PASSENGER"));
    }

    @Test
    void passengerCannotOpenAdminWorkspace() throws Exception {
        String response = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"phone":"13800000001","password":"123456"}
                                """))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String token = objectMapper.readTree(response).path("data").path("token").asText();
        mockMvc.perform(get("/api/admin/workspace")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(40301));
    }

    @Test
    void wrongPasswordIsRejected() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"phone":"13800000001","password":"wrong-password"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(40101));
    }

    @Test
    void passengerCanQuoteAndCreateOrder() throws Exception {
        String loginResponse = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"phone":"13800000001","password":"123456"}
                                """))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String token = objectMapper.readTree(loginResponse).path("data").path("token").asText();
        String citiesResponse = mockMvc.perform(get("/api/passenger/cities")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].name").value("上海市"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        long cityId = objectMapper.readTree(citiesResponse).path("data").get(0).path("id").asLong();
        String request = """
                {
                  "cityId": %d,
                  "origin": {
                    "name": "人民广场",
                    "latitude": 31.2304,
                    "longitude": 121.4737
                  },
                  "destination": {
                    "name": "虹桥火车站",
                    "latitude": 31.1968,
                    "longitude": 121.3206
                  }
                }
                """.formatted(cityId);

        mockMvc.perform(post("/api/passenger/orders/quote")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalFare").isNumber());

        String createOrderResponse = mockMvc.perform(post("/api/passenger/orders")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("DISPATCHING"))
                .andExpect(jsonPath("$.data.orderNo").isNotEmpty())
                .andReturn()
                .getResponse()
                .getContentAsString();
        long orderId = objectMapper.readTree(createOrderResponse).path("data").path("id").asLong();

        mockMvc.perform(get("/api/passenger/orders/{id}/dispatch-explanation", orderId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.orderId").value(orderId))
                .andExpect(jsonPath("$.data.decisionSummary").isNotEmpty())
                .andExpect(jsonPath("$.data.weights.length()").value(4))
                .andExpect(jsonPath("$.data.candidates.length()").value(5))
                .andExpect(jsonPath("$.data.candidates[0].reasons.length()").isNumber());

        mockMvc.perform(get("/api/passenger/orders/{id}/timeline", orderId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.events.length()").value(1))
                .andExpect(jsonPath("$.data.events[0].toStatus").value("DISPATCHING"));

        mockMvc.perform(get("/api/passenger/orders/recent")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].status").value("DISPATCHING"));
    }

    @Test
    void driverCanAcceptAndAdvanceOrder() throws Exception {
        long cityId = getCityId();
        String passengerToken = login("13800000001");
        String orderRequest = orderRequest(cityId);

        String createdResponse = mockMvc.perform(post("/api/passenger/orders")
                        .header("Authorization", "Bearer " + passengerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderRequest))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        long orderId = objectMapper.readTree(createdResponse).path("data").path("id").asLong();

        String driverToken = login("13800000002");
        mockMvc.perform(get("/api/driver/workspace")
                        .header("Authorization", "Bearer " + driverToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.vehiclePlate").value("沪A·R2026"));

        mockMvc.perform(put("/api/driver/work-status")
                        .header("Authorization", "Bearer " + driverToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"workStatus":"ONLINE"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.workStatus").value("ONLINE"));

        mockMvc.perform(put("/api/driver/location")
                        .header("Authorization", "Bearer " + driverToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"latitude":31.2310,"longitude":121.4740}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.latitude").value(31.231))
                .andExpect(jsonPath("$.data.longitude").value(121.474));

        mockMvc.perform(get("/api/driver/orders/pending")
                        .header("Authorization", "Bearer " + driverToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].status").value("DISPATCHING"));

        mockMvc.perform(post("/api/driver/orders/{id}/accept", orderId)
                        .header("Authorization", "Bearer " + driverToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("ACCEPTED"));

        mockMvc.perform(get("/api/passenger/orders/{id}/driver-location", orderId)
                        .header("Authorization", "Bearer " + passengerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.orderStatus").value("ACCEPTED"))
                .andExpect(jsonPath("$.data.vehiclePlate").isNotEmpty())
                .andExpect(jsonPath("$.data.latitude").isNumber());

        mockMvc.perform(get("/api/passenger/orders/{id}/route", orderId)
                        .param("phase", "PICKUP")
                        .header("Authorization", "Bearer " + passengerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.phase").value("PICKUP"))
                .andExpect(jsonPath("$.data.polyline.length()").value(2));

        mockMvc.perform(post("/api/driver/orders/{id}/accept", orderId)
                        .header("Authorization", "Bearer " + driverToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(40911));

        advance(driverToken, orderId, "ARRIVE_PICKUP", "PICKUP_ARRIVED");
        advance(driverToken, orderId, "START_TRIP", "IN_TRIP");
        advance(driverToken, orderId, "ARRIVE_DESTINATION", "DROPOFF_ARRIVED");
        advance(driverToken, orderId, "REQUEST_PAYMENT", "PENDING_PAYMENT");

        String firstPayment = mockMvc.perform(post("/api/passenger/orders/{id}/pay", orderId)
                        .header("Authorization", "Bearer " + passengerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"paymentMethod":"SIMULATED"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.orderStatus").value("COMPLETED"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        String secondPayment = mockMvc.perform(post("/api/passenger/orders/{id}/pay", orderId)
                        .header("Authorization", "Bearer " + passengerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"paymentMethod":"SIMULATED"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.orderStatus").value("COMPLETED"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertEquals(
                objectMapper.readTree(firstPayment).path("data").path("paymentNo").asText(),
                objectMapper.readTree(secondPayment).path("data").path("paymentNo").asText()
        );

        mockMvc.perform(post("/api/passenger/orders/{id}/rating", orderId)
                        .header("Authorization", "Bearer " + passengerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"rating":5,"comment":"司机沟通清楚，行程顺利"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.orderId").value(orderId))
                .andExpect(jsonPath("$.data.rating").value(5))
                .andExpect(jsonPath("$.data.driverRating").isNumber())
                .andExpect(jsonPath("$.data.driverServiceScore").isNumber());

        mockMvc.perform(post("/api/passenger/orders/{id}/rating", orderId)
                        .header("Authorization", "Bearer " + passengerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"rating":4}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(40926));

        mockMvc.perform(get("/api/passenger/orders/recent")
                        .header("Authorization", "Bearer " + passengerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].rated").value(true));

        String currentOrderResponse = mockMvc.perform(get("/api/driver/orders/current")
                        .header("Authorization", "Bearer " + driverToken))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        assertTrue(objectMapper.readTree(currentOrderResponse).path("data").isNull());

        String adminToken = login("13800000000");
        mockMvc.perform(get("/api/admin/overview")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalOrders").isNumber())
                .andExpect(jsonPath("$.data.onlineDrivers").isNumber());

        mockMvc.perform(get("/api/admin/orders/{id}", orderId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.order.status").value("COMPLETED"))
                .andExpect(jsonPath("$.data.events.length()").value(8))
                .andExpect(jsonPath("$.data.candidates.length()").value(5))
                .andExpect(jsonPath("$.data.payment.paymentNo").isNotEmpty());

        mockMvc.perform(post("/api/admin/orders/{id}/refund", orderId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"reason":"运营复核：服务异常"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.orderStatus").value("REFUNDED"))
                .andExpect(jsonPath("$.data.refundNo").isNotEmpty());

        mockMvc.perform(get("/api/admin/orders/export")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.parseMediaType("text/csv")))
                .andExpect(content().string(containsString("订单号")));
    }

    @Test
    void passengerCanSaveAndReuseCommonPlaces() throws Exception {
        String passengerToken = login("13800000001");
        String savedResponse = mockMvc.perform(post("/api/passenger/saved-places")
                        .header("Authorization", "Bearer " + passengerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "label": "HOME",
                                  "name": "西北工业大学长安校区",
                                  "address": "西安市长安区",
                                  "latitude": 34.032,
                                  "longitude": 108.762
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.label").value("HOME"))
                .andExpect(jsonPath("$.data.name").value("西北工业大学长安校区"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        long savedPlaceId = objectMapper.readTree(savedResponse).path("data").path("id").asLong();
        mockMvc.perform(get("/api/passenger/saved-places")
                        .header("Authorization", "Bearer " + passengerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1));

        mockMvc.perform(delete("/api/passenger/saved-places/{id}", savedPlaceId)
                        .header("Authorization", "Bearer " + passengerToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/passenger/saved-places")
                        .header("Authorization", "Bearer " + passengerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));
    }

    @Test
    void tripCanBeSharedAndSafetyEventResolved() throws Exception {
        long cityId = getCityId();
        String passengerToken = login("13800000001");
        String driverToken = login("13800000002");
        String adminToken = login("13800000000");

        String createdResponse = mockMvc.perform(post("/api/passenger/orders")
                        .header("Authorization", "Bearer " + passengerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderRequest(cityId)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        long orderId = objectMapper.readTree(createdResponse).path("data").path("id").asLong();

        mockMvc.perform(put("/api/driver/work-status")
                        .header("Authorization", "Bearer " + driverToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"workStatus":"ONLINE"}
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/driver/orders/{id}/accept", orderId)
                        .header("Authorization", "Bearer " + driverToken))
                .andExpect(status().isOk());
        advance(driverToken, orderId, "ARRIVE_PICKUP", "PICKUP_ARRIVED");
        advance(driverToken, orderId, "START_TRIP", "IN_TRIP");

        String shareResponse = mockMvc.perform(post("/api/passenger/orders/{id}/share", orderId)
                        .header("Authorization", "Bearer " + passengerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.shareCode").isNotEmpty())
                .andReturn()
                .getResponse()
                .getContentAsString();
        String shareCode = objectMapper.readTree(shareResponse).path("data").path("shareCode").asText();

        mockMvc.perform(get("/api/public/trips/{code}", shareCode))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("IN_TRIP"))
                .andExpect(jsonPath("$.data.originName").value("人民广场"));

        String safetyResponse = mockMvc.perform(post("/api/driver/orders/{id}/safety-events", orderId)
                        .header("Authorization", "Bearer " + driverToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "eventType": "LONG_STOP",
                                  "description": "车辆在非终点区域持续停留超过 10 分钟"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("OPEN"))
                .andReturn()
                .getResponse()
                .getContentAsString();
        long safetyEventId = objectMapper.readTree(safetyResponse).path("data").path("id").asLong();

        mockMvc.perform(put("/api/admin/safety-events/{id}/resolve", safetyEventId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": "RESOLVED",
                                  "resolution": "管理员已联系司乘双方，确认安全"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("RESOLVED"));
    }

    @Test
    void passengerCanCancelDispatchingOrder() throws Exception {
        long cityId = getCityId();
        String passengerToken = login("13800000001");
        String createdResponse = mockMvc.perform(post("/api/passenger/orders")
                        .header("Authorization", "Bearer " + passengerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderRequest(cityId)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        long orderId = objectMapper.readTree(createdResponse).path("data").path("id").asLong();

        mockMvc.perform(post("/api/passenger/orders/{id}/cancel", orderId)
                        .header("Authorization", "Bearer " + passengerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"reason":"乘客临时改变行程"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CANCELED"));
    }

    @Test
    void adminCanManageDriversVehiclesAndPriceRules() throws Exception {
        String adminToken = login("13800000000");

        mockMvc.perform(get("/api/admin/drivers")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").isNumber())
                .andExpect(jsonPath("$.data[0].maskedPhone").isNotEmpty());

        String vehiclesResponse = mockMvc.perform(get("/api/admin/vehicles")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        long vehicleId = objectMapper.readTree(vehiclesResponse).path("data").get(0).path("id").asLong();

        mockMvc.perform(post("/api/admin/vehicles")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"plateNo":"沪A·T9001","model":"测试车辆","color":"蓝色","seats":5}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.plateNo").value("沪A·T9001"));

        long driverUserId = objectMapper.readTree(mockMvc.perform(get("/api/admin/drivers")
                                .header("Authorization", "Bearer " + adminToken))
                        .andReturn().getResponse().getContentAsString())
                .path("data").get(0).path("userId").asLong();
        mockMvc.perform(put("/api/admin/drivers/{id}/vehicle", driverUserId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"vehicleId":%d}
                                """.formatted(vehicleId)))
                .andExpect(status().isOk());

        String rulesResponse = mockMvc.perform(get("/api/admin/price-rules")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        long ruleId = objectMapper.readTree(rulesResponse).path("data").get(0).path("id").asLong();

        mockMvc.perform(put("/api/admin/price-rules/{id}", ruleId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "baseFare": 14.00,
                                  "includedKm": 3.00,
                                  "pricePerKm": 2.80,
                                  "pricePerMinute": 0.60
                                }
                                """))
                .andExpect(status().isOk());
    }

    @Test
    void passengerCanSeeFourCitiesAndDriverCanSwitchCity() throws Exception {
        String passengerToken = login("13800000001");
        mockMvc.perform(get("/api/passenger/cities")
                        .header("Authorization", "Bearer " + passengerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(4));

        String driverToken = login("13800000002");
        String citiesResponse = mockMvc.perform(get("/api/driver/cities")
                        .header("Authorization", "Bearer " + driverToken))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        long beijingId = objectMapper.readTree(citiesResponse).path("data").get(1).path("id").asLong();

        mockMvc.perform(put("/api/driver/city")
                        .header("Authorization", "Bearer " + driverToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"cityId":%d}
                                """.formatted(beijingId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.cityName").value("北京市"));
    }

    @Test
    void adminCanOpenACityAndPassengerCanFindIt() throws Exception {
        String adminToken = login("13800000000");
        String openedResponse = mockMvc.perform(post("/api/admin/cities")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "杭州市",
                                  "code": "330100",
                                  "baseFare": 12.00,
                                  "includedKm": 3.00,
                                  "pricePerKm": 2.50,
                                  "pricePerMinute": 0.50
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("杭州市"))
                .andReturn()
                .getResponse()
                .getContentAsString();
        long cityId = objectMapper.readTree(openedResponse).path("data").path("id").asLong();

        String passengerToken = login("13800000001");
        mockMvc.perform(get("/api/passenger/cities")
                        .param("keywords", "杭州")
                        .header("Authorization", "Bearer " + passengerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));

        String registeredDriverResponse = mockMvc.perform(post("/api/auth/register/driver")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "displayName": "杭州司机测试",
                                  "phone": "13900000001",
                                  "password": "123456",
                                  "cityId": %d,
                                  "plateNo": "浙A·T1001",
                                  "model": "测试车型",
                                  "color": "白色",
                                  "seats": 5
                                }
                                """.formatted(cityId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.auditStatus").value("PENDING"))
                .andReturn()
                .getResponse()
                .getContentAsString();
        long registeredDriverUserId = objectMapper.readTree(registeredDriverResponse)
                .path("data").path("userId").asLong();

        mockMvc.perform(get("/api/passenger/cities")
                        .param("keywords", "杭州")
                        .header("Authorization", "Bearer " + passengerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));

        mockMvc.perform(put("/api/admin/drivers/{id}/audit", registeredDriverUserId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"auditStatus":"APPROVED","reason":"课程演示审核通过"}
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/passenger/cities")
                        .param("keywords", "杭州")
                        .header("Authorization", "Bearer " + passengerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].name").value("杭州市"));

        mockMvc.perform(put("/api/admin/cities/{id}/status", cityId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"INACTIVE"}
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/passenger/cities")
                        .param("keywords", "杭州")
                        .header("Authorization", "Bearer " + passengerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));
    }

    private String login(String phone) throws Exception {
        String response = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"phone":"%s","password":"123456"}
                                """.formatted(phone)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return objectMapper.readTree(response).path("data").path("token").asText();
    }

    private long getCityId() throws Exception {
        String token = login("13800000001");
        String response = mockMvc.perform(get("/api/passenger/cities")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return objectMapper.readTree(response).path("data").get(0).path("id").asLong();
    }

    private String orderRequest(long cityId) {
        return """
                {
                  "cityId": %d,
                  "origin": {
                    "name": "人民广场",
                    "latitude": 31.2304,
                    "longitude": 121.4737
                  },
                  "destination": {
                    "name": "上海火车站",
                    "latitude": 31.2495,
                    "longitude": 121.4552
                  }
                }
                """.formatted(cityId);
    }

    private void advance(String token, long orderId, String action, String expectedStatus) throws Exception {
        mockMvc.perform(put("/api/driver/orders/{id}/status", orderId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"action":"%s"}
                                """.formatted(action)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value(expectedStatus));
    }
}
