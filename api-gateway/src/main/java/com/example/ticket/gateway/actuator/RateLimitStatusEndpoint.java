package com.example.ticket.gateway.actuator;

import com.example.ticket.gateway.filter.FallbackRateLimitFilter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.actuate.endpoint.annotation.Endpoint;
import org.springframework.boot.actuate.endpoint.annotation.ReadOperation;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * 限流状态监控端点
 * 访问: /actuator/rate-limit-status
 */
@Slf4j
@Component
@Endpoint(id = "rate-limit-status")
public class RateLimitStatusEndpoint {

    private final FallbackRateLimitFilter fallbackRateLimitFilter;

    public RateLimitStatusEndpoint(FallbackRateLimitFilter fallbackRateLimitFilter) {
        this.fallbackRateLimitFilter = fallbackRateLimitFilter;
    }
    
    @ReadOperation
    public Map<String, Object> getStatus() {
        Map<String, Object> status = new HashMap<>();
        
        boolean redisAvailable = fallbackRateLimitFilter.isRedisAvailable();
        
        status.put("mode", redisAvailable ? "redis" : "local-memory");
        status.put("redisAvailable", redisAvailable);
        status.put("fallbackActive", !redisAvailable);
        status.put("timestamp", System.currentTimeMillis());
        status.put("description", redisAvailable ? 
            "使用Redis分布式限流（精确）" : 
            "使用本地内存限流（兜底方案，多实例下不够精确）");
        
        return status;
    }
}
