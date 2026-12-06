package com.rideplatform.driver.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rideplatform.driver.entity.Vehicle;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface VehicleMapper extends BaseMapper<Vehicle> {
}

