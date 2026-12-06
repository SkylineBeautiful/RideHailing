package com.rideplatform.map.controller;

import com.rideplatform.common.api.ApiResponse;
import com.rideplatform.map.config.AmapProperties;
import com.rideplatform.map.dto.MapClientConfigResponse;
import com.rideplatform.map.dto.DetectedCityResponse;
import com.rideplatform.map.dto.PlaceOption;
import com.rideplatform.map.service.AmapService;
import com.rideplatform.order.dto.CityOption;
import com.rideplatform.order.entity.ServiceCity;
import com.rideplatform.order.mapper.ServiceCityMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import javax.servlet.http.HttpServletRequest;

import java.util.List;

@RestController
public class MapController {

    private final AmapProperties properties;
    private final AmapService amapService;
    private final ServiceCityMapper cityMapper;

    public MapController(
            AmapProperties properties,
            AmapService amapService,
            ServiceCityMapper cityMapper
    ) {
        this.properties = properties;
        this.amapService = amapService;
        this.cityMapper = cityMapper;
    }

    @GetMapping("/api/system/client-config")
    public ApiResponse<MapClientConfigResponse> clientConfig() {
        return ApiResponse.success(new MapClientConfigResponse(
                hasText(properties.getWebKey()) && hasText(properties.getWebSecurityCode()),
                properties.getWebKey(),
                properties.getWebSecurityCode()
        ));
    }

    @GetMapping("/api/passenger/map/places")
    public ApiResponse<List<PlaceOption>> searchPlaces(
            @RequestParam String keywords,
            @RequestParam(required = false, defaultValue = "上海市") String city
    ) {
        return ApiResponse.success(amapService.searchPlaces(keywords, city));
    }

    @GetMapping("/api/passenger/map/current-city")
    public ApiResponse<DetectedCityResponse> currentCity(
            @RequestParam double longitude,
            @RequestParam double latitude
    ) {
        String cityName = amapService.reverseGeocodeCity(longitude, latitude);
        if (cityName == null) {
            return ApiResponse.success(new DetectedCityResponse(
                    null, null, false, "暂时无法识别当前城市"
            ));
        }
        ServiceCity openCity = cityMapper.selectOne(new LambdaQueryWrapper<ServiceCity>()
                .eq(ServiceCity::getName, cityName)
                .eq(ServiceCity::getStatus, "ACTIVE")
                .last("LIMIT 1"));
        boolean serviceable = openCity != null
                && !cityMapper.findPassengerVisibleCities(cityName).isEmpty();
        return ApiResponse.success(new DetectedCityResponse(
                cityName,
                openCity == null ? null : new CityOption(openCity.getId(), openCity.getCode(), openCity.getName()),
                serviceable,
                serviceable ? "已根据当前位置切换服务城市" : "当前城市暂未开通或暂无接单司机"
        ));
    }

    @GetMapping("/api/passenger/map/current-city-by-ip")
    public ApiResponse<DetectedCityResponse> currentCityByIp(
            @RequestHeader(value = "X-Real-IP", required = false) String realIp,
            HttpServletRequest request
    ) {
        String ip = realIp == null || realIp.isBlank() ? request.getRemoteAddr() : realIp;
        return detectCity(amapService.ipCity(ip));
    }

    @GetMapping("/api/passenger/map/nearby")
    public ApiResponse<List<PlaceOption>> nearbyPlaces(
            @RequestParam double longitude,
            @RequestParam double latitude
    ) {
        return ApiResponse.success(amapService.nearbyPlaces(longitude, latitude));
    }

    private ApiResponse<DetectedCityResponse> detectCity(String cityName) {
        if (cityName == null) {
            return ApiResponse.success(new DetectedCityResponse(
                    null, null, false, "暂时无法识别当前城市"
            ));
        }
        ServiceCity openCity = cityMapper.selectOne(new LambdaQueryWrapper<ServiceCity>()
                .eq(ServiceCity::getName, cityName)
                .eq(ServiceCity::getStatus, "ACTIVE")
                .last("LIMIT 1"));
        boolean serviceable = openCity != null
                && !cityMapper.findPassengerVisibleCities(cityName).isEmpty();
        return ApiResponse.success(new DetectedCityResponse(
                cityName,
                openCity == null ? null : new CityOption(openCity.getId(), openCity.getCode(), openCity.getName()),
                serviceable,
                serviceable ? "已根据当前位置切换服务城市" : "当前城市暂未开通或暂无接单司机"
        ));
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}

