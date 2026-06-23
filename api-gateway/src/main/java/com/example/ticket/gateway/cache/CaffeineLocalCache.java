package com.example.ticket.gateway.cache;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

/**
 * 网关层 Caffeine 本地缓存
 * 
 * 作用：拦截热点无效 key，防止穿透到 Redis 布隆过滤器
 * 场景：频繁查询不存在的订单号、用户ID等
 * 
 * 缓存策略：
 * - 最大容量：10,000 条
 * - 过期时间：5 分钟（短 TTL，避免数据不一致）
 * - 记录不存在的数据（negative cache）
 */
@Slf4j
@Component
public class CaffeineLocalCache {

    /**
     * 无效 key 缓存（负向缓存）
     * 存储不存在的 key，快速拒绝重复请求
     */
    private final Cache<String, Boolean> negativeCache;

    /**
     * 热点数据缓存（正向缓存）
     * 存储高频访问的有效数据标识
     */
    private final Cache<String, String> hotDataCache;

    public CaffeineLocalCache() {
        // 初始化负向缓存：存储不存在的 key
        this.negativeCache = Caffeine.newBuilder()
                .maximumSize(10_000)  // 最大 10,000 条
                .expireAfterWrite(5, TimeUnit.MINUTES)  // 5 分钟过期
                .recordStats()  // 开启统计
                .build();

        // 初始化热点数据缓存
        this.hotDataCache = Caffeine.newBuilder()
                .maximumSize(5_000)  // 最大 5,000 条
                .expireAfterWrite(10, TimeUnit.MINUTES)  // 10 分钟过期
                .recordStats()  // 开启统计
                .build();

        log.info("Caffeine 本地缓存初始化完成");
    }

    /**
     * 检查 key 是否在负向缓存中（是否是不存在的 key）
     *
     * @param key 缓存键
     * @return true=已确认不存在，false=需要继续查询
     */
    public boolean isNegativeCached(String key) {
        Boolean cached = negativeCache.getIfPresent(key);
        if (cached != null) {
            log.debug("[负向缓存命中] key: {}", key);
            return true;
        }
        return false;
    }

    /**
     * 将 key 标记为不存在（加入负向缓存）
     *
     * @param key 缓存键
     */
    public void markAsNotExists(String key) {
        negativeCache.put(key, Boolean.TRUE);
        log.debug("[负向缓存写入] key: {}", key);
    }

    /**
     * 检查是否为热点数据
     *
     * @param key 缓存键
     * @return 热点数据值，null 表示非热点
     */
    public String getHotData(String key) {
        String value = hotDataCache.getIfPresent(key);
        if (value != null) {
            log.debug("[热点缓存命中] key: {}", key);
        }
        return value;
    }

    /**
     * 设置热点数据
     *
     * @param key   缓存键
     * @param value 缓存值
     */
    public void setHotData(String key, String value) {
        hotDataCache.put(key, value);
        log.debug("[热点缓存写入] key: {}, value: {}", key, value);
    }

    /**
     * 移除负向缓存
     *
     * @param key 缓存键
     */
    public void invalidateNegative(String key) {
        negativeCache.invalidate(key);
        log.debug("[负向缓存清除] key: {}", key);
    }

    /**
     * 移除热点缓存
     *
     * @param key 缓存键
     */
    public void invalidateHotData(String key) {
        hotDataCache.invalidate(key);
        log.debug("[热点缓存清除] key: {}", key);
    }

    /**
     * 获取缓存统计信息
     *
     * @return 统计信息字符串
     */
    public String getStats() {
        return String.format(
                "负向缓存 - 命中率: %.2f%%, 总请求: %d, 命中: %d, 当前大小: %d\n" +
                        "热点缓存 - 命中率: %.2f%%, 总请求: %d, 命中: %d, 当前大小: %d",
                negativeCache.stats().hitRate() * 100,
                negativeCache.stats().requestCount(),
                negativeCache.stats().hitCount(),
                negativeCache.estimatedSize(),
                hotDataCache.stats().hitRate() * 100,
                hotDataCache.stats().requestCount(),
                hotDataCache.stats().hitCount(),
                hotDataCache.estimatedSize()
        );
    }

    /**
     * 清空所有缓存（用于测试或紧急刷新）
     */
    public void clearAll() {
        negativeCache.invalidateAll();
        hotDataCache.invalidateAll();
        log.warn("Caffeine 本地缓存已清空");
    }
}
