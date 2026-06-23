package com.example.ticket.order.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.ticket.order.cache.OrderCacheService;
import com.example.ticket.order.entity.Order;
import com.example.ticket.order.mapper.OrderMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 订单服务类（集成多层缓存）
 */
@Service
public class OrderService {

    @Autowired
    private OrderMapper orderMapper;
    
    @Autowired
    private OrderCacheService orderCacheService;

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
        
        // 预热缓存
        orderCacheService.warmupOrderCache(order);
        
        return order;
    }

    /**
     * 根据ID查询订单（带缓存）
     */
    public Order getOrderById(Long id) {
        Order order = orderMapper.selectById(id);
        if (order != null && order.getOrderNo() != null) {
            // 将订单加入缓存
            orderCacheService.warmupOrderCache(order);
        }
        return order;
    }

    /**
     * 根据订单号查询订单（带缓存）
     */
    public Order getByOrderNo(String orderNo) {
        return orderCacheService.getOrderWithCache(orderNo);
    }

    /**
     * 根据用户ID查询订单列表（带缓存）
     */
    public List<Order> getOrdersByUserId(Long userId) {
        return orderCacheService.getUserOrdersWithCache(String.valueOf(userId));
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
     * 取消订单（清除缓存）
     */
    public Order cancelOrder(Long id) {
        Order order = orderMapper.selectById(id);
        if (order != null) {
            Order updateOrder = new Order();
            updateOrder.setId(id);
            updateOrder.setStatus(2);
            updateOrder.setUpdateTime(LocalDateTime.now());
            orderMapper.updateById(updateOrder);
            
            // 清除缓存
            if (order.getOrderNo() != null) {
                orderCacheService.invalidateOrderCache(order.getOrderNo());
            }
            if (order.getUserId() != null) {
                orderCacheService.invalidateUserOrdersCache(String.valueOf(order.getUserId()));
            }
            
            return orderMapper.selectById(id);
        }
        return null;
    }

    /**
     * 支付订单（清除缓存）
     */
    public Order payOrder(Long id) {
        Order order = orderMapper.selectById(id);
        if (order != null) {
            Order updateOrder = new Order();
            updateOrder.setId(id);
            updateOrder.setStatus(1);
            updateOrder.setUpdateTime(LocalDateTime.now());
            orderMapper.updateById(updateOrder);
            
            // 清除缓存
            if (order.getOrderNo() != null) {
                orderCacheService.invalidateOrderCache(order.getOrderNo());
            }
            if (order.getUserId() != null) {
                orderCacheService.invalidateUserOrdersCache(String.valueOf(order.getUserId()));
            }
            
            return orderMapper.selectById(id);
        }
        return null;
    }

    /**
     * 完成订单（清除缓存）
     */
    public Order completeOrder(Long id) {
        Order order = orderMapper.selectById(id);
        if (order != null) {
            Order updateOrder = new Order();
            updateOrder.setId(id);
            updateOrder.setStatus(3);
            updateOrder.setUpdateTime(LocalDateTime.now());
            orderMapper.updateById(updateOrder);
            
            // 清除缓存
            if (order.getOrderNo() != null) {
                orderCacheService.invalidateOrderCache(order.getOrderNo());
            }
            if (order.getUserId() != null) {
                orderCacheService.invalidateUserOrdersCache(String.valueOf(order.getUserId()));
            }
            
            return orderMapper.selectById(id);
        }
        return null;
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
