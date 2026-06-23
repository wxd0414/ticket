package com.example.ticket.order.cache;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.ticket.order.entity.Order;
import com.example.ticket.order.mapper.OrderMapper;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 订单缓存服务（业务层 Redis 热点缓存）
 * 
 * 架构层次：
 * 1. Caffeine 本地缓存（L1）- 微秒级，存储超热点数据
 * 2. Redis 分布式缓存（L2）- 毫秒级，存储热点数据
 * 3. MySQL 数据库（L3）- 持久化存储
 * 
 * 缓存策略：
 * - 单个订单：TTL 30分钟，热点订单延长至2小时
 * - 用户订单列表：TTL 10分钟
 * - 缓存更新：先更新数据库，再删除缓存（Cache Aside Pattern）
 */
@Slf4j
@Service
public class OrderCacheService {

    private final OrderMapper orderMapper;
    private final RedisTemplate<String, Object> redisTemplate;

    // Caffeine L1 缓存：超热点订单
    private final Cache<String, Order> hotOrderCache;

    // Redis Key 前缀
    private static final String ORDER_KEY_PREFIX = "order:";
    private static final String USER_ORDERS_KEY_PREFIX = "user:orders:";
    private static final String HOT_ORDER_KEY_PREFIX = "hot:order:";

    // TTL 配置
    private static final Duration ORDER_TTL = Duration.ofMinutes(30);
    private static final Duration HOT_ORDER_TTL = Duration.ofHours(2);
    private static final Duration USER_ORDERS_TTL = Duration.ofMinutes(10);

    public OrderCacheService(OrderMapper orderMapper, RedisTemplate<String, Object> redisTemplate) {
        this.orderMapper = orderMapper;
        this.redisTemplate = redisTemplate;

        // 初始化 Caffeine L1 缓存
        this.hotOrderCache = Caffeine.newBuilder()
                .maximumSize(1000)  // 最多 1000 个超热点订单
                .expireAfterWrite(5, TimeUnit.MINUTES)  // 5 分钟过期
                .recordStats()
                .build();

        log.info("订单缓存服务初始化完成");
    }

    /**
     * 根据订单号查询订单（带缓存）
     *
     * @param orderNo 订单号
     * @return 订单信息
     */
    public Order getOrderWithCache(String orderNo) {
        String orderKey = ORDER_KEY_PREFIX + orderNo;
        String hotOrderKey = HOT_ORDER_KEY_PREFIX + orderNo;

        // ===== L1: Caffeine 本地缓存（超热点）=====
        Order cachedOrder = hotOrderCache.getIfPresent(hotOrderKey);
        if (cachedOrder != null) {
            log.debug("[L1缓存命中] 订单号: {}", orderNo);
            return cachedOrder;
        }

        // ===== L2: Redis 分布式缓存（热点）=====
        try {
            cachedOrder = (Order) redisTemplate.opsForValue().get(orderKey);
            if (cachedOrder != null) {
                log.debug("[L2缓存命中] 订单号: {}", orderNo);
                
                // 回写到 L1 缓存
                hotOrderCache.put(hotOrderKey, cachedOrder);
                
                return cachedOrder;
            }
        } catch (Exception e) {
            log.error("[L2缓存异常] 订单号: {}, 错误: {}", orderNo, e.getMessage());
            // Redis 异常时降级到数据库
        }

        // ===== L3: MySQL 数据库查询 =====
        log.debug("[缓存未命中] 从数据库查询订单: {}", orderNo);
        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Order::getOrderNo, orderNo);
        Order order = orderMapper.selectOne(wrapper);

        if (order != null) {
            // 异步写入缓存（不阻塞响应）
            cacheOrder(orderNo, order);
        }

        return order;
    }

    /**
     * 查询用户订单列表（带缓存）
     *
     * @param userId 用户ID
     * @return 订单列表
     */
    public List<Order> getUserOrdersWithCache(String userId) {
        String userOrdersKey = USER_ORDERS_KEY_PREFIX + userId;

        // ===== L2: Redis 缓存用户订单列表 =====
        try {
            @SuppressWarnings("unchecked")
            List<Order> cachedOrders = (List<Order>) redisTemplate.opsForValue().get(userOrdersKey);
            if (cachedOrders != null) {
                log.debug("[L2缓存命中] 用户订单列表: {}", userId);
                return cachedOrders;
            }
        } catch (Exception e) {
            log.error("[L2缓存异常] 用户ID: {}, 错误: {}", userId, e.getMessage());
        }

        // ===== L3: MySQL 数据库查询 =====
        log.debug("[缓存未命中] 从数据库查询用户订单: {}", userId);
        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Order::getUserId, userId)
                .orderByDesc(Order::getCreateTime);
        List<Order> orders = orderMapper.selectList(wrapper);

        if (orders != null && !orders.isEmpty()) {
            // 写入缓存
            try {
                redisTemplate.opsForValue().set(userOrdersKey, orders, USER_ORDERS_TTL.toMillis(), TimeUnit.MILLISECONDS);
                log.debug("[L2缓存写入] 用户订单列表: {}, 数量: {}", userId, orders.size());
            } catch (Exception e) {
                log.error("[L2缓存写入失败] 用户ID: {}", userId, e);
            }
        }

        return orders;
    }

    /**
     * 缓存订单数据
     *
     * @param orderNo 订单号
     * @param order   订单对象
     */
    private void cacheOrder(String orderNo, Order order) {
        String orderKey = ORDER_KEY_PREFIX + orderNo;
        String hotOrderKey = HOT_ORDER_KEY_PREFIX + orderNo;

        try {
            // 写入 L2 Redis 缓存
            redisTemplate.opsForValue().set(orderKey, order, ORDER_TTL.toMillis(), TimeUnit.MILLISECONDS);
            log.debug("[L2缓存写入] 订单号: {}", orderNo);

            // 判断是否为热点订单（简单策略：可以根据访问频率统计优化）
            if (isHotOrder(order)) {
                hotOrderCache.put(hotOrderKey, order);
                log.debug("[L1缓存写入] 热点订单: {}", orderNo);
            }
        } catch (Exception e) {
            log.error("[缓存写入失败] 订单号: {}", orderNo, e);
        }
    }

    /**
     * 判断是否为热点订单
     *
     * @param order 订单对象
     * @return true=热点订单
     */
    private boolean isHotOrder(Order order) {
        // 简单策略：最近创建的订单视为热点
        // 实际项目中可以基于访问频率、订单金额等综合判断
        if (order.getCreateTime() == null) {
            return false;
        }
        
        // 计算时间差（30分钟内）
        java.time.LocalDateTime thirtyMinutesAgo = java.time.LocalDateTime.now().minusMinutes(30);
        return order.getCreateTime().isAfter(thirtyMinutesAgo);
    }

    /**
     * 清除订单缓存（更新/删除订单时调用）
     *
     * @param orderNo 订单号
     */
    public void invalidateOrderCache(String orderNo) {
        String orderKey = ORDER_KEY_PREFIX + orderNo;
        String hotOrderKey = HOT_ORDER_KEY_PREFIX + orderNo;

        try {
            // 删除 L2 Redis 缓存
            redisTemplate.delete(orderKey);
            log.debug("[L2缓存清除] 订单号: {}", orderNo);
        } catch (Exception e) {
            log.error("[L2缓存清除失败] 订单号: {}", orderNo, e);
        }

        // 删除 L1 Caffeine 缓存
        hotOrderCache.invalidate(hotOrderKey);
        log.debug("[L1缓存清除] 订单号: {}", orderNo);
    }

    /**
     * 清除用户订单列表缓存
     *
     * @param userId 用户ID
     */
    public void invalidateUserOrdersCache(String userId) {
        String userOrdersKey = USER_ORDERS_KEY_PREFIX + userId;

        try {
            redisTemplate.delete(userOrdersKey);
            log.debug("[L2缓存清除] 用户订单列表: {}", userId);
        } catch (Exception e) {
            log.error("[L2缓存清除失败] 用户ID: {}", userId, e);
        }
    }

    /**
     * 创建订单后预热缓存
     *
     * @param order 新创建的订单
     */
    public void warmupOrderCache(Order order) {
        if (order != null && order.getOrderNo() != null) {
            cacheOrder(order.getOrderNo(), order);
            
            // 同时清除用户订单列表缓存（下次查询时会重新加载）
            if (order.getUserId() != null) {
                invalidateUserOrdersCache(String.valueOf(order.getUserId()));
            }
        }
    }

    /**
     * 获取缓存统计信息
     *
     * @return 统计信息
     */
    public String getCacheStats() {
        return String.format(
                "L1 Caffeine 缓存 - 命中率: %.2f%%, 总请求: %d, 命中: %d, 当前大小: %d",
                hotOrderCache.stats().hitRate() * 100,
                hotOrderCache.stats().requestCount(),
                hotOrderCache.stats().hitCount(),
                hotOrderCache.estimatedSize()
        );
    }

    /**
     * 清空所有缓存（谨慎使用）
     */
    public void clearAllCache() {
        try {
            // 清空 Redis 缓存
            redisTemplate.keys(ORDER_KEY_PREFIX + "*").forEach(redisTemplate::delete);
            redisTemplate.keys(USER_ORDERS_KEY_PREFIX + "*").forEach(redisTemplate::delete);
            redisTemplate.keys(HOT_ORDER_KEY_PREFIX + "*").forEach(redisTemplate::delete);
            log.warn("[缓存清空] Redis 缓存已清空");
        } catch (Exception e) {
            log.error("[缓存清空失败] Redis", e);
        }

        // 清空 Caffeine 缓存
        hotOrderCache.invalidateAll();
        log.warn("[缓存清空] Caffeine 缓存已清空");
    }
}
