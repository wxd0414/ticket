package com.example.ticket.order.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.ticket.order.entity.Ticket;
import org.apache.ibatis.annotations.Mapper;

/**
 * 机票信息Mapper接口
 */
@Mapper
public interface TicketMapper extends BaseMapper<Ticket> {
    
}
