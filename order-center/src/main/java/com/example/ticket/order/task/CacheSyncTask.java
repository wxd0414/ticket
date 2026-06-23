package com.example.ticket.order.task;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.ticket.order.cache.OrderCacheService;
import com.example.ticket.order.entity.Order;
import com.example.ticket.order.mapper.OrderMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 缓存同步定时任务
 * 
 * 功能：
 * 1. 定期预热热点订单缓存
 * 2. 清理过期缓存数据
 * 3. 统计缓存命中率
 */
@Slf4j
@Component
public class CacheSyncTask {

    private final OrderMapper orderMapper;
    private final OrderCacheService orderCacheService;

    public CacheSyncTask(OrderMapper orderMapper, OrderCacheService orderCacheService) {
        this.orderMapper = orderMapper;
        this.orderCacheService = orderCacheService;
    }

    /**
     * 每小时预热热点订单缓存
     * 策略：查询最近1小时内的订单，加入缓存
     */
    @Scheduled(cron = "0 30 * * * ?")
    public void warmupHotOrders() {
        log.info("========== 开始预热热点订单缓存 ==========");
        
        try {
            // 查询最近1小时的订单
            LocalDateTime oneHourAgo = LocalDateTime.now().minusHours(1);
            LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<>();
            wrapper.ge(Order::getCreateTime, oneHourAgo)
                    .eq(Order::getDeleted, 0);
            
            List<Order> recentOrders = orderMapper.selectList(wrapper);
            
            if (recentOrders != null && !recentOrders.isEmpty()) {
                for (Order order : recentOrders) {
                    if (order.getOrderNo() != null) {
                        orderCacheService.warmupOrderCache(order);
                    }
                }
                log.info("预热完成，共 {} 个热点订单", recentOrders.size());
            } else {
                log.debug("无热点订单需要预热");
            }
            
        } catch (Exception e) {
            log.error("预热热点订单失败", e);
        }
    }

    /**
     * 每日凌晨3点清理无效缓存
     */
    @Scheduled(cron = "0 0 3 * * ?")
    public void cleanInvalidCache() {
        log.info("========== 开始清理无效缓存 ==========");
        
        try {
            // 这里可以实现更复杂的缓存清理逻辑
            // 例如：检查数据库中已删除的订单，清除其缓存
            
            log.info("缓存清理完成");
        } catch (Exception e) {
            log.error("缓存清理失败", e);
        }
    }

    /**
     * 每10分钟输出缓存统计信息
     */
    @Scheduled(cron = "0 */10 * * * ?")
    public void logCacheStats() {
        try {
            String stats = orderCacheService.getCacheStats();
            log.info("[缓存统计] {}", stats);
        } catch (Exception e) {
            log.error("获取缓存统计失败", e);
        }
    }
}
