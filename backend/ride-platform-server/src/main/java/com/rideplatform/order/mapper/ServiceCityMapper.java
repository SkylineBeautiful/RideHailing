package com.rideplatform.order.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rideplatform.order.entity.ServiceCity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ServiceCityMapper extends BaseMapper<ServiceCity> {

    @Select("""
            <script>
            SELECT city.*
            FROM service_city city
            WHERE city.status = 'ACTIVE'
              AND EXISTS (
                  SELECT 1
                  FROM price_rule rule
                  WHERE rule.city_id = city.id AND rule.status = 'ACTIVE'
              )
              AND EXISTS (
                  SELECT 1
                  FROM driver_profile driver
                  WHERE driver.city_id = city.id
                    AND driver.audit_status = 'APPROVED'
              )
              <if test="keywords != null and keywords != ''">
                AND city.name LIKE CONCAT('%', #{keywords}, '%')
              </if>
            ORDER BY city.sort_order, city.id
            </script>
            """)
    List<ServiceCity> findPassengerVisibleCities(@Param("keywords") String keywords);
}

