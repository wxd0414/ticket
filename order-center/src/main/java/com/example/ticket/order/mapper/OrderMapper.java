package com.example.ticket.order.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.ticket.order.entity.Order;
import org.apache.ibatis.annotations.Mapper;

/**
 * 订单Mapper接口
 */
@Mapper
public interface OrderMapper extends BaseMapper<Order> {
    // BaseMapper已经提供了常用的CRUD方法:
    // - selectList() - 查询列表
    // - selectById() - 根据ID查询
    // - insert() - 插入
    // - updateById() - 根据ID更新
    // - deleteById() - 根据ID删除
    // 等等...
}
