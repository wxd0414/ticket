package com.example.ticket.gateway.actuator;

import com.example.ticket.gateway.bloom.RedisBloomFilter;
import com.example.ticket.gateway.cache.DistributedCaffeineCache;
import org.springframework.boot.actuate.endpoint.annotation.Endpoint;
import org.springframework.boot.actuate.endpoint.annotation.ReadOperation;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * 缓存状态监控端点
 * 
 * 访问方式：GET http://localhost:8081/actuator/cache-status
 */
@Component
@Endpoint(id = "cache-status")
public class CacheStatusEndpoint {

    private final DistributedCaffeineCache caffeineCache;
    private final RedisBloomFilter bloomFilter;

    public CacheStatusEndpoint(DistributedCaffeineCache caffeineCache, RedisBloomFilter bloomFilter) {
        this.caffeineCache = caffeineCache;
        this.bloomFilter = bloomFilter;
    }

    @ReadOperation
    public Map<String, Object> getCacheStatus() {
        Map<String, Object> status = new HashMap<>();
        
        // Caffeine 本地缓存状态
        Map<String, String> caffeineStats = new HashMap<>();
        caffeineStats.put("details", caffeineCache.getStats());
        status.put("caffeine_local_cache", caffeineStats);
        
        // Redis 布隆过滤器状态
        Map<String, String> bloomStats = new HashMap<>();
        bloomStats.put("details", bloomFilter.getStats());
        status.put("redis_bloom_filter", bloomStats);
        
        // 整体架构信息
        Map<String, String> architecture = new HashMap<>();
        architecture.put("layer1", "Caffeine Local Cache (微秒级)");
        architecture.put("layer2", "Redis Bloom Filter (毫秒级)");
        architecture.put("layer3", "Business Service Redis Cache");
        architecture.put("layer4", "MySQL Database");
        status.put("architecture", architecture);
        
        status.put("timestamp", System.currentTimeMillis());
        
        return status;
    }
}
