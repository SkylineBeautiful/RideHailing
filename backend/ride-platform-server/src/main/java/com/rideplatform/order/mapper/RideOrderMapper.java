package com.rideplatform.order.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rideplatform.order.entity.RideOrder;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface RideOrderMapper extends BaseMapper<RideOrder> {
}

