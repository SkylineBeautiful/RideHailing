package com.rideplatform.map.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rideplatform.common.exception.BusinessException;
import com.rideplatform.map.config.AmapProperties;
import com.rideplatform.map.dto.MapPoint;
import com.rideplatform.map.dto.GeoCityOption;
import com.rideplatform.map.dto.PlaceOption;
import com.rideplatform.map.dto.RoutePlan;
import com.rideplatform.order.dto.PlaceRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class AmapService {

    private static final Logger log = LoggerFactory.getLogger(AmapService.class);

    private final AmapProperties properties;
    private final ObjectMapper objectMapper;
    private final RestTemplate restTemplate = new RestTemplate();

    public AmapService(AmapProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    public boolean isEnabled() {
        return hasText(properties.getServiceKey());
    }

    public List<PlaceOption> searchPlaces(String keywords, String cityName) {
        requireServiceKey();
        URI uri = UriComponentsBuilder
                .fromHttpUrl("https://restapi.amap.com/v3/place/text")
                .queryParam("key", properties.getServiceKey())
                .queryParam("keywords", keywords)
                .queryParam("city", cityName)
                .queryParam("citylimit", "true")
                .queryParam("offset", "10")
                .queryParam("page", "1")
                .queryParam("extensions", "base")
                .build()
                .encode()
                .toUri();

        JsonNode response = request(uri);
        if (!"1".equals(response.path("status").asText())) {
            throw new BusinessException(HttpStatus.BAD_GATEWAY, 50210,
                    response.path("info").asText("高德地点搜索失败"));
        }

        List<PlaceOption> places = new ArrayList<>();
        for (JsonNode poi : response.path("pois")) {
            String location = poi.path("location").asText();
            MapPoint point = parsePoint(location);
            if (point == null) {
                continue;
            }
            places.add(new PlaceOption(
                    poi.path("id").asText(),
                    poi.path("name").asText(),
                    poi.path("address").asText(""),
                    point.latitude(),
                    point.longitude(),
                    null,
                    "",
                    ""
            ));
        }
        return places;
    }

    public List<GeoCityOption> searchCities(String keywords) {
        requireServiceKey();
        URI uri = UriComponentsBuilder
                .fromHttpUrl("https://restapi.amap.com/v3/config/district")
                .queryParam("key", properties.getServiceKey())
                .queryParam("keywords", keywords)
                .queryParam("subdistrict", "1")
                .queryParam("extensions", "base")
                .build()
                .encode()
                .toUri();

        JsonNode response = request(uri);
        if (!"1".equals(response.path("status").asText())) {
            throw new BusinessException(HttpStatus.BAD_GATEWAY, 50212,
                    response.path("info").asText("高德城市查询失败"));
        }

        List<GeoCityOption> cities = new ArrayList<>();
        for (JsonNode district : response.path("districts")) {
            collectCities(district, "", cities);
        }
        return cities.stream()
                .distinct()
                .limit(20)
                .toList();
    }

    public MapPoint cityCenter(String cityName) {
        requireServiceKey();
        URI uri = UriComponentsBuilder
                .fromHttpUrl("https://restapi.amap.com/v3/config/district")
                .queryParam("key", properties.getServiceKey())
                .queryParam("keywords", cityName)
                .queryParam("subdistrict", "0")
                .queryParam("extensions", "base")
                .build()
                .encode()
                .toUri();
        JsonNode response = request(uri);
        if (!"1".equals(response.path("status").asText())) {
            return null;
        }
        return parsePoint(response.path("districts").path(0).path("center").asText(""));
    }

    public String reverseGeocodeCity(double longitude, double latitude) {
        requireServiceKey();
        URI uri = UriComponentsBuilder
                .fromHttpUrl("https://restapi.amap.com/v3/geocode/regeo")
                .queryParam("key", properties.getServiceKey())
                .queryParam("location", longitude + "," + latitude)
                .queryParam("extensions", "base")
                .queryParam("radius", "1000")
                .build()
                .encode()
                .toUri();
        JsonNode response = request(uri);
        if (!"1".equals(response.path("status").asText())) {
            return null;
        }
        JsonNode component = response.path("regeocode").path("addressComponent");
        String city = component.path("city").asText("");
        if (city.isBlank()) {
            city = component.path("province").asText("");
        }
        return city.isBlank() ? null : city;
    }

    public List<PlaceOption> nearbyPlaces(double longitude, double latitude) {
        requireServiceKey();
        URI uri = UriComponentsBuilder
                .fromHttpUrl("https://restapi.amap.com/v3/place/around")
                .queryParam("key", properties.getServiceKey())
                .queryParam("location", longitude + "," + latitude)
                .queryParam("radius", "1500")
                .queryParam("sortrule", "distance")
                .queryParam("offset", "20")
                .queryParam("page", "1")
                .queryParam("extensions", "base")
                .build()
                .encode()
                .toUri();
        JsonNode response = request(uri);
        if (!"1".equals(response.path("status").asText())) {
            return List.of();
        }

        List<PlaceOption> places = new ArrayList<>();
        for (JsonNode poi : response.path("pois")) {
            MapPoint point = parsePoint(poi.path("location").asText(""));
            String name = poi.path("name").asText("");
            if (point == null || name.isBlank()) {
                continue;
            }
            int distanceMeters = poi.path("distance").asInt(Integer.MAX_VALUE);
            String type = poi.path("type").asText("");
            places.add(new PlaceOption(
                    poi.path("id").asText(),
                    name,
                    poi.path("address").asText(""),
                    point.latitude(),
                    point.longitude(),
                    distanceMeters,
                    type,
                    recommendationReason(name, type, distanceMeters)
            ));
        }
        return places.stream()
                .distinct()
                .sorted(Comparator.comparingInt((PlaceOption place) -> landmarkPriority(place.name(), place.type()))
                        .reversed()
                        .thenComparingInt(PlaceOption::distanceMeters))
                .limit(8)
                .toList();
    }

    public String ipCity(String ipAddress) {
        requireServiceKey();
        UriComponentsBuilder builder = UriComponentsBuilder
                .fromHttpUrl("https://restapi.amap.com/v3/ip")
                .queryParam("key", properties.getServiceKey());
        if (ipAddress != null && !ipAddress.isBlank()
                && !ipAddress.startsWith("10.")
                && !ipAddress.startsWith("192.168.")
                && !ipAddress.startsWith("172.")) {
            builder.queryParam("ip", ipAddress);
        }
        JsonNode response = request(builder.build().encode().toUri());
        if (!"1".equals(response.path("status").asText())) {
            return null;
        }
        String city = response.path("city").asText("");
        if (city.isBlank()) {
            city = response.path("province").asText("");
        }
        return city.isBlank() ? null : city;
    }

    public RoutePlan route(PlaceRequest origin, PlaceRequest destination) {
        if (!isEnabled()) {
            return null;
        }

        URI uri = UriComponentsBuilder
                .fromHttpUrl("https://restapi.amap.com/v3/direction/driving")
                .queryParam("key", properties.getServiceKey())
                .queryParam("origin", coordinate(origin.longitude(), origin.latitude()))
                .queryParam("destination", coordinate(destination.longitude(), destination.latitude()))
                .queryParam("extensions", "all")
                .queryParam("strategy", "0")
                .build()
                .encode()
                .toUri();

        try {
            JsonNode response = request(uri);
            JsonNode path = response.path("route").path("paths").path(0);
            if (!"1".equals(response.path("status").asText()) || path.isMissingNode()) {
                log.warn("AMap route unavailable: {}", response.path("info").asText());
                return null;
            }

            double distanceKm = path.path("distance").asDouble() / 1000.0;
            int durationMinutes = Math.max(1, (int) Math.ceil(path.path("duration").asDouble() / 60.0));
            List<MapPoint> polyline = new ArrayList<>();
            for (JsonNode step : path.path("steps")) {
                for (String coordinate : step.path("polyline").asText("").split(";")) {
                    MapPoint point = parsePoint(coordinate);
                    if (point != null) {
                        polyline.add(point);
                    }
                }
            }
            return new RoutePlan(
                    BigDecimal.valueOf(distanceKm).setScale(2, RoundingMode.HALF_UP),
                    durationMinutes,
                    "AMAP",
                    polyline
            );
        } catch (BusinessException exception) {
            log.warn("AMap route failed: {}", exception.getMessage());
            return null;
        }
    }

    private JsonNode request(URI uri) {
        try {
            String body = restTemplate.getForObject(uri, String.class);
            return objectMapper.readTree(body);
        } catch (RestClientException | java.io.IOException exception) {
            throw new BusinessException(HttpStatus.BAD_GATEWAY, 50211, "高德服务暂时不可用");
        }
    }

    private String coordinate(BigDecimal longitude, BigDecimal latitude) {
        return longitude.stripTrailingZeros().toPlainString()
                + "," + latitude.stripTrailingZeros().toPlainString();
    }

    private MapPoint parsePoint(String value) {
        if (value == null || value.isBlank() || !value.contains(",")) {
            return null;
        }
        String[] parts = value.split(",", 2);
        return new MapPoint(new BigDecimal(parts[0]), new BigDecimal(parts[1]));
    }

    private void collectCities(JsonNode district, String province, List<GeoCityOption> result) {
        String level = district.path("level").asText();
        String name = district.path("name").asText();
        String currentProvince = "province".equals(level) ? name : province;
        if ("city".equals(level) && !name.isBlank()) {
            result.add(new GeoCityOption(
                    name,
                    district.path("adcode").asText(),
                    currentProvince
            ));
        }
        for (JsonNode child : district.path("districts")) {
            collectCities(child, currentProvince, result);
        }
    }

    private int landmarkPriority(String name, String type) {
        String text = (name + " " + type).toLowerCase();
        int score = 0;
        if (containsAny(text, "大学", "学院", "校区", "学校")) {
            score += 100;
        }
        if (containsAny(text, "地铁站", "火车站", "客运站", "机场", "交通设施服务")) {
            score += 95;
        }
        if (containsAny(text, "广场", "中心", "大厦", "大楼", "商务住宅")) {
            score += 75;
        }
        if (containsAny(text, "医院", "公园", "风景名胜", "体育馆", "图书馆")) {
            score += 70;
        }
        if (containsAny(text, "公寓", "小区", "宿舍", "门")) {
            score += 45;
        }
        if (containsAny(text, "警务室", "餐厅", "食堂", "超市", "便利店", "小吃", "包子",
                "停车", "厕所", "公共卫生间", "出入口")) {
            score -= 70;
        }
        if (score > 0) {
            score += 20;
        }
        return score;
    }

    private String recommendationReason(String name, String type, int distanceMeters) {
        String distance = distanceMeters == Integer.MAX_VALUE
                ? "位于附近"
                : "距你约 " + distanceMeters + " 米";
        String text = (name + " " + type).toLowerCase();
        if (containsAny(text, "大学", "学院", "校区", "学校")) {
            return distance + "，校区出入口辨识度高";
        }
        if (containsAny(text, "地铁站", "火车站", "机场", "交通设施服务")) {
            return distance + "，交通枢纽便于会合";
        }
        if (containsAny(text, "广场", "中心", "大厦", "大楼")) {
            return distance + "，建筑地标明显";
        }
        return distance + "，可作为步行会合点";
    }

    private boolean containsAny(String text, String... keywords) {
        for (String keyword : keywords) {
            if (text.contains(keyword.toLowerCase())) {
                return true;
            }
        }
        return false;
    }

    private void requireServiceKey() {
        if (!isEnabled()) {
            throw new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, 50310, "尚未配置高德 Web 服务密钥");
        }
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}

