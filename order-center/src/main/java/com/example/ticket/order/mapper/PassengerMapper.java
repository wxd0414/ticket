package com.example.ticket.order.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.ticket.order.entity.Passenger;
import org.apache.ibatis.annotations.Mapper;

/**
 * 乘客信息Mapper接口
 */
@Mapper
public interface PassengerMapper extends BaseMapper<Passenger> {
    
}
