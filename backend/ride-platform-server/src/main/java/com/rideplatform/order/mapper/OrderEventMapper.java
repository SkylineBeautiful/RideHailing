package com.rideplatform.order.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rideplatform.order.entity.OrderEvent;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface OrderEventMapper extends BaseMapper<OrderEvent> {
}

