package com.example.ticket.gateway.bloom;

import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RBloomFilter;
import org.redisson.api.RedissonClient;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import java.util.concurrent.TimeUnit;

/**
 * 分布式 Redis 布隆过滤器
 * 
 * 作用：全局黑名单 / 不存在 key 预判，防止缓存穿透
 * 场景：订单号、用户ID等海量数据的存在性判断
 * 
 * 优势：
 * - 空间效率极高（1亿数据仅需 ~100MB）
 * - 查询速度极快（O(1) 复杂度）
 * - 分布式共享（多实例一致）
 * 
 * 注意：
 * - 存在误判率（可配置，默认 1%）
 * - 不支持删除元素（需定期重建）
 */
@Slf4j
@Component
public class RedisBloomFilter {

    private final RedissonClient redissonClient;

    /**
     * 订单号布隆过滤器
     */
    private RBloomFilter<String> orderBloomFilter;

    /**
     * 用户ID布隆过滤器
     */
    private RBloomFilter<String> userBloomFilter;

    /**
     * 黑名单布隆过滤器（被封禁的用户/IP）
     */
    private RBloomFilter<String> blacklistBloomFilter;

    // 布隆过滤器配置
    private static final long EXPECTED_INSERTIONS = 10_000_000L; // 预期插入量：1000万
    private static final double FALSE_POSITIVE_PROBABILITY = 0.01; // 误判率：1%

    public RedisBloomFilter(RedissonClient redissonClient) {
        this.redissonClient = redissonClient;
    }

    @PostConstruct
    public void init() {
        try {
            // 初始化订单号布隆过滤器
            orderBloomFilter = redissonClient.getBloomFilter("bloom:orders");
            if (!orderBloomFilter.isExists()) {
                orderBloomFilter.tryInit(EXPECTED_INSERTIONS, FALSE_POSITIVE_PROBABILITY);
                log.info("订单号布隆过滤器初始化完成 - 预期容量: {}, 误判率: {}%", 
                        EXPECTED_INSERTIONS, FALSE_POSITIVE_PROBABILITY * 100);
            } else {
                log.info("订单号布隆过滤器已存在，跳过初始化");
            }

            // 初始化用户ID布隆过滤器
            userBloomFilter = redissonClient.getBloomFilter("bloom:users");
            if (!userBloomFilter.isExists()) {
                userBloomFilter.tryInit(EXPECTED_INSERTIONS, FALSE_POSITIVE_PROBABILITY);
                log.info("用户ID布隆过滤器初始化完成");
            } else {
                log.info("用户ID布隆过滤器已存在，跳过初始化");
            }

            // 初始化黑名单布隆过滤器
            blacklistBloomFilter = redissonClient.getBloomFilter("bloom:blacklist");
            if (!blacklistBloomFilter.isExists()) {
                blacklistBloomFilter.tryInit(1_000_000L, 0.001); // 100万，误判率 0.1%
                log.info("黑名单布隆过滤器初始化完成");
            } else {
                log.info("黑名单布隆过滤器已存在，跳过初始化");
            }

            log.info("Redis 布隆过滤器全部初始化完成");
        } catch (Exception e) {
            log.error("Redis 布隆过滤器初始化失败", e);
            throw new RuntimeException("布隆过滤器初始化失败", e);
        }
    }

    /**
     * 检查订单号是否可能存在
     *
     * @param orderNo 订单号
     * @return true=可能存在（需进一步查询），false=一定不存在（快速拒绝）
     */
    public boolean mightContainOrder(String orderNo) {
        return orderBloomFilter.contains(orderNo);
    }

    /**
     * 添加订单号到布隆过滤器
     *
     * @param orderNo 订单号
     */
    public void addOrder(String orderNo) {
        orderBloomFilter.add(orderNo);
        log.debug("[布隆过滤器] 添加订单号: {}", orderNo);
    }

    /**
     * 批量添加订单号
     *
     * @param orderNos 订单号列表
     */
    public void addOrders(java.util.Collection<String> orderNos) {
        for (String orderNo : orderNos) {
            orderBloomFilter.add(orderNo);
        }
        log.info("[布隆过滤器] 批量添加 {} 个订单号", orderNos.size());
    }

    /**
     * 检查用户ID是否可能存在
     *
     * @param userId 用户ID
     * @return true=可能存在，false=一定不存在
     */
    public boolean mightContainUser(String userId) {
        return userBloomFilter.contains(userId);
    }

    /**
     * 添加用户ID到布隆过滤器
     *
     * @param userId 用户ID
     */
    public void addUser(String userId) {
        userBloomFilter.add(userId);
    }

    /**
     * 检查是否在黑名单中
     *
     * @param key 用户ID或IP
     * @return true=在黑名单中，false=不在黑名单中
     */
    public boolean isBlacklisted(String key) {
        return blacklistBloomFilter.contains(key);
    }

    /**
     * 添加到黑名单
     *
     * @param key 用户ID或IP
     */
    public void addToBlacklist(String key) {
        blacklistBloomFilter.add(key);
        log.warn("[黑名单] 添加: {}", key);
    }

    /**
     * 获取布隆过滤器统计信息
     *
     * @return 统计信息
     */
    public String getStats() {
        return String.format(
                "订单布隆过滤器 - 元素数量: %d, 预期容量: %d, 误判率: %.2f%%\n" +
                        "用户布隆过滤器 - 元素数量: %d, 预期容量: %d, 误判率: %.2f%%\n" +
                        "黑名单布隆过滤器 - 元素数量: %d, 预期容量: %d, 误判率: %.2f%%",
                orderBloomFilter.count(), EXPECTED_INSERTIONS, FALSE_POSITIVE_PROBABILITY * 100,
                userBloomFilter.count(), EXPECTED_INSERTIONS, FALSE_POSITIVE_PROBABILITY * 100,
                blacklistBloomFilter.count(), 1_000_000L, 0.001 * 100
        );
    }

    /**
     * 重建布隆过滤器（清空后重新加载）
     * 用于离线任务每日全量刷新
     */
    public void rebuildOrderBloomFilter(java.util.Collection<String> allOrderNos) {
        log.info("[布隆过滤器] 开始重建订单布隆过滤器，数据量: {}", allOrderNos.size());
        
        // 创建新的布隆过滤器
        RBloomFilter<String> newFilter = redissonClient.getBloomFilter("bloom:orders:new");
        newFilter.tryInit(EXPECTED_INSERTIONS, FALSE_POSITIVE_PROBABILITY);
        
        // 批量添加数据
        for (String orderNo : allOrderNos) {
            newFilter.add(orderNo);
        }
        
        // 原子替换
        redissonClient.getKeys().rename("bloom:orders:new", "bloom:orders");
        
        log.info("[布隆过滤器] 订单布隆过滤器重建完成");
    }

    /**
     * 清空所有布隆过滤器（谨慎使用）
     */
    public void clearAll() {
        orderBloomFilter.delete();
        userBloomFilter.delete();
        blacklistBloomFilter.delete();
        log.warn("[布隆过滤器] 所有布隆过滤器已清空，需要重新初始化");
        init();
    }
}
