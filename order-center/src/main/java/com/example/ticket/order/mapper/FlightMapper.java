package com.example.ticket.order.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.ticket.order.entity.Flight;
import org.apache.ibatis.annotations.Mapper;

/**
 * 航班信息Mapper接口
 */
@Mapper
public interface FlightMapper extends BaseMapper<Flight> {
    
}
