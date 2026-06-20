package com.example.ticket.order.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.ticket.order.entity.Order;
import com.example.ticket.order.mapper.OrderMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 订单服务类
 */
@Service
public class OrderService {

    @Autowired
    private OrderMapper orderMapper;

    /**
     * 创建订单
     */
    public Order createOrder(Long userId, String productName, Integer quantity, BigDecimal price) {
        Order order = new Order();
        order.setOrderNo(generateOrderNo());
        order.setUserId(userId);
        order.setTotalAmount(price.multiply(new BigDecimal(quantity)));
        order.setStatus(0); // 待支付
        order.setCreateTime(LocalDateTime.now());
        order.setUpdateTime(LocalDateTime.now());
        
        orderMapper.insert(order);
        return order;
    }

    /**
     * 根据ID查询订单
     */
    public Order getOrderById(Long id) {
        return orderMapper.selectById(id);
    }

    /**
     * 根据订单号查询订单
     */
    public Order getByOrderNo(String orderNo) {
        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Order::getOrderNo, orderNo);
        return orderMapper.selectOne(wrapper);
    }

    /**
     * 根据用户ID查询订单列表
     */
    public List<Order> getOrdersByUserId(Long userId) {
        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Order::getUserId, userId);
        return orderMapper.selectList(wrapper);
    }

    /**
     * 根据状态查询订单列表
     */
    public List<Order> getOrdersByStatus(Integer status) {
        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Order::getStatus, status);
        return orderMapper.selectList(wrapper);
    }

    /**
     * 查询所有订单
     */
    public List<Order> getAllOrders() {
        return orderMapper.selectList(null);
    }

    /**
     * 条件查询订单(支持分页)
     */
    public List<Order> getOrdersByCondition(String orderNo, Long userId, Integer status, 
                                             Integer page, Integer size) {
        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<>();
        
        // 订单号模糊查询
        if (orderNo != null && !orderNo.trim().isEmpty()) {
            wrapper.like(Order::getOrderNo, orderNo);
        }
        
        // 用户ID精确查询
        if (userId != null) {
            wrapper.eq(Order::getUserId, userId);
        }
        
        // 订单状态精确查询
        if (status != null) {
            wrapper.eq(Order::getStatus, status);
        }
        
        // 未删除的订单
        wrapper.eq(Order::getDeleted, 0);
        
        // 按创建时间降序
        wrapper.orderByDesc(Order::getCreateTime);
        
        // 分页
        int offset = (page - 1) * size;
        wrapper.last("LIMIT " + offset + ", " + size);
        
        return orderMapper.selectList(wrapper);
    }

    /**
     * 统计符合条件的订单总数
     */
    public Long countOrdersByCondition(String orderNo, Long userId, Integer status) {
        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<>();
        
        if (orderNo != null && !orderNo.trim().isEmpty()) {
            wrapper.like(Order::getOrderNo, orderNo);
        }
        if (userId != null) {
            wrapper.eq(Order::getUserId, userId);
        }
        if (status != null) {
            wrapper.eq(Order::getStatus, status);
        }
        wrapper.eq(Order::getDeleted, 0);
        
        return orderMapper.selectCount(wrapper);
    }

    /**
     * 取消订单
     */
    public Order cancelOrder(Long id) {
        Order order = new Order();
        order.setId(id);
        order.setStatus(2);
        order.setUpdateTime(LocalDateTime.now());
        orderMapper.updateById(order);
        return orderMapper.selectById(id);
    }

    /**
     * 支付订单
     */
    public Order payOrder(Long id) {
        Order order = new Order();
        order.setId(id);
        order.setStatus(1);
        order.setUpdateTime(LocalDateTime.now());
        orderMapper.updateById(order);
        return orderMapper.selectById(id);
    }

    /**
     * 完成订单
     */
    public Order completeOrder(Long id) {
        Order order = new Order();
        order.setId(id);
        order.setStatus(3);
        order.setUpdateTime(LocalDateTime.now());
        orderMapper.updateById(order);
        return orderMapper.selectById(id);
    }

    /**
     * 删除订单
     */
    public void deleteOrder(Long id) {
        orderMapper.deleteById(id);
    }

    /**
     * 生成订单号
     */
    private String generateOrderNo() {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
        return "ORD" + LocalDateTime.now().format(formatter) + 
               String.format("%04d", (int)(Math.random() * 10000));
    }
}
