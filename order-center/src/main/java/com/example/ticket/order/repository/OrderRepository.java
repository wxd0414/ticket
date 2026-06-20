package com.example.ticket.order.repository;

import com.example.ticket.order.entity.Order;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 订单仓储类 (使用内存存储,实际项目中可替换为数据库)
 */
@Repository
public class OrderRepository {
    
    private final Map<Long, Order> orderStorage = new ConcurrentHashMap<>();
    private final AtomicLong idGenerator = new AtomicLong(1);

    /**
     * 保存订单
     */
    public Order save(Order order) {
        if (order.getId() == null) {
            order.setId(idGenerator.getAndIncrement());
        }
        if (order.getCreateTime() == null) {
            order.setCreateTime(LocalDateTime.now());
        }
        order.setUpdateTime(LocalDateTime.now());
        orderStorage.put(order.getId(), order);
        return order;
    }

    /**
     * 根据ID查询订单
     */
    public Order findById(Long id) {
        return orderStorage.get(id);
    }

    /**
     * 根据订单号查询订单
     */
    public Order findByOrderNo(String orderNo) {
        return orderStorage.values().stream()
                .filter(order -> order.getOrderNo().equals(orderNo))
                .findFirst()
                .orElse(null);
    }

    /**
     * 根据用户ID查询订单列表
     */
    public List<Order> findByUserId(Long userId) {
        return orderStorage.values().stream()
                .filter(order -> order.getUserId().equals(userId))
                .toList();
    }

    /**
     * 根据状态查询订单列表
     */
    public List<Order> findByStatus(Integer status) {
        return orderStorage.values().stream()
                .filter(order -> order.getStatus().equals(status))
                .toList();
    }

    /**
     * 查询所有订单
     */
    public List<Order> findAll() {
        return new ArrayList<>(orderStorage.values());
    }

    /**
     * 删除订单
     */
    public void deleteById(Long id) {
        orderStorage.remove(id);
    }

    /**
     * 更新订单状态
     */
    public Order updateStatus(Long id, Integer status) {
        Order order = orderStorage.get(id);
        if (order != null) {
            order.setStatus(status);
            order.setUpdateTime(LocalDateTime.now());
            orderStorage.put(id, order);
        }
        return order;
    }
}
