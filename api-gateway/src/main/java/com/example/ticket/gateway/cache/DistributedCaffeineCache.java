package com.example.ticket.gateway.cache;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

/**
 * 支持分布式同步的 Caffeine 本地缓存
 * 
 * 分布式同步策略：
 * 1. 本地缓存：Caffeine（微秒级查询）
 * 2. 跨实例同步：Redis Pub/Sub（毫秒级广播）
 * 3. 最终一致：短 TTL + 定期失效
 * 
 * 工作流程：
 * - 实例 A 更新负向缓存 → 发布消息到 Redis Channel
 * - 实例 B/C/D 订阅该 Channel → 接收消息 → 更新本地缓存
 */
@Slf4j
@Component
public class DistributedCaffeineCache implements MessageListener {

    private final RedisTemplate<String, Object> redisTemplate;

    /**
     * 无效 key 缓存（负向缓存）
     */
    private final Cache<String, Boolean> negativeCache;

    /**
     * 热点数据缓存（正向缓存）
     */
    private final Cache<String, String> hotDataCache;

    // Redis Channel 名称
    private static final String NEGATIVE_CACHE_CHANNEL = "cache:negative:update";
    private static final String HOT_DATA_CACHE_CHANNEL = "cache:hotdata:update";
    private static final String INVALIDATE_CHANNEL = "cache:invalidate";

    public DistributedCaffeineCache(RedisTemplate<String, Object> redisTemplate) {
        this.redisTemplate = redisTemplate;

        // 初始化负向缓存
        this.negativeCache = Caffeine.newBuilder()
                .maximumSize(10_000)
                .expireAfterWrite(5, TimeUnit.MINUTES)
                .recordStats()
                .build();

        // 初始化热点数据缓存
        this.hotDataCache = Caffeine.newBuilder()
                .maximumSize(5_000)
                .expireAfterWrite(10, TimeUnit.MINUTES)
                .recordStats()
                .build();
    }

    @PostConstruct
    public void init() {
        // 订阅 Redis Channel，监听其他实例的缓存更新
        redisTemplate.getConnectionFactory().getConnection().subscribe(
                this,
                NEGATIVE_CACHE_CHANNEL.getBytes(StandardCharsets.UTF_8),
                HOT_DATA_CACHE_CHANNEL.getBytes(StandardCharsets.UTF_8),
                INVALIDATE_CHANNEL.getBytes(StandardCharsets.UTF_8)
        );
        
        log.info("分布式 Caffeine 缓存初始化完成，已订阅同步频道");
    }

    /**
     * 检查 key 是否在负向缓存中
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
     * 将 key 标记为不存在（加入负向缓存）并广播
     *
     * @param key 缓存键
     */
    public void markAsNotExists(String key) {
        // 1. 更新本地缓存
        negativeCache.put(key, Boolean.TRUE);
        log.debug("[负向缓存写入] key: {}", key);

        // 2. 广播到其他实例
        broadcastNegativeUpdate(key);
    }

    /**
     * 检查是否为热点数据
     */
    public String getHotData(String key) {
        String value = hotDataCache.getIfPresent(key);
        if (value != null) {
            log.debug("[热点缓存命中] key: {}", key);
        }
        return value;
    }

    /**
     * 设置热点数据并广播
     */
    public void setHotData(String key, String value) {
        // 1. 更新本地缓存
        hotDataCache.put(key, value);
        log.debug("[热点缓存写入] key: {}, value: {}", key, value);

        // 2. 广播到其他实例
        broadcastHotDataUpdate(key, value);
    }

    /**
     * 移除负向缓存并广播
     */
    public void invalidateNegative(String key) {
        // 1. 清除本地缓存
        negativeCache.invalidate(key);
        log.debug("[负向缓存清除] key: {}", key);

        // 2. 广播到其他实例
        broadcastInvalidate("negative", key);
    }

    /**
     * 移除热点缓存并广播
     */
    public void invalidateHotData(String key) {
        // 1. 清除本地缓存
        hotDataCache.invalidate(key);
        log.debug("[热点缓存清除] key: {}", key);

        // 2. 广播到其他实例
        broadcastInvalidate("hotdata", key);
    }

    /**
     * Redis Pub/Sub 消息监听器
     * 接收其他实例的缓存更新消息
     */
    @Override
    public void onMessage(Message message, byte[] pattern) {
        try {
            String channel = new String(message.getChannel(), StandardCharsets.UTF_8);
            String body = new String(message.getBody(), StandardCharsets.UTF_8);

            log.debug("[收到缓存同步消息] Channel: {}, Body: {}", channel, body);

            switch (channel) {
                case NEGATIVE_CACHE_CHANNEL:
                    // 收到负向缓存更新消息
                    negativeCache.put(body, Boolean.TRUE);
                    log.debug("[同步负向缓存] key: {}", body);
                    break;

                case HOT_DATA_CACHE_CHANNEL:
                    // 收到热点数据更新消息（格式：key:value）
                    String[] parts = body.split(":", 2);
                    if (parts.length == 2) {
                        hotDataCache.put(parts[0], parts[1]);
                        log.debug("[同步热点缓存] key: {}, value: {}", parts[0], parts[1]);
                    }
                    break;

                case INVALIDATE_CHANNEL:
                    // 收到缓存失效消息（格式：type:key）
                    String[] invalidateParts = body.split(":", 2);
                    if (invalidateParts.length == 2) {
                        String type = invalidateParts[0];
                        String key = invalidateParts[1];
                        
                        if ("negative".equals(type)) {
                            negativeCache.invalidate(key);
                            log.debug("[同步清除负向缓存] key: {}", key);
                        } else if ("hotdata".equals(type)) {
                            hotDataCache.invalidate(key);
                            log.debug("[同步清除热点缓存] key: {}", key);
                        }
                    }
                    break;
            }
        } catch (Exception e) {
            log.error("[缓存同步失败] 处理消息异常", e);
        }
    }

    /**
     * 广播负向缓存更新
     */
    private void broadcastNegativeUpdate(String key) {
        try {
            redisTemplate.convertAndSend(NEGATIVE_CACHE_CHANNEL, key);
            log.debug("[广播负向缓存] key: {}", key);
        } catch (Exception e) {
            log.error("[广播失败] 负向缓存同步异常", e);
            // 广播失败不影响本地缓存，降级为仅本地有效
        }
    }

    /**
     * 广播热点数据更新
     */
    private void broadcastHotDataUpdate(String key, String value) {
        try {
            String message = key + ":" + value;
            redisTemplate.convertAndSend(HOT_DATA_CACHE_CHANNEL, message);
            log.debug("[广播热点缓存] key: {}", key);
        } catch (Exception e) {
            log.error("[广播失败] 热点缓存同步异常", e);
        }
    }

    /**
     * 广播缓存失效
     */
    private void broadcastInvalidate(String type, String key) {
        try {
            String message = type + ":" + key;
            redisTemplate.convertAndSend(INVALIDATE_CHANNEL, message);
            log.debug("[广播缓存失效] type: {}, key: {}", type, key);
        } catch (Exception e) {
            log.error("[广播失败] 缓存失效同步异常", e);
        }
    }

    /**
     * 获取缓存统计信息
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
     * 清空所有缓存并广播
     */
    public void clearAll() {
        negativeCache.invalidateAll();
        hotDataCache.invalidateAll();
        log.warn("本地缓存已清空");

        // 广播清空消息（可选，谨慎使用）
        // redisTemplate.convertAndSend(INVALIDATE_CHANNEL, "all:*");
    }
}
