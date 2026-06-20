package com.example.ticket.gateway.filter;

import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Redis健康检查与本地限流兜底过滤器
 * 
 * 工作原理：
 * 1. 定期检查Redis连接状态
 * 2. Redis正常时：由RequestRateLimiter处理（基于Redis）
 * 3. Redis故障时：启用本地内存限流（每个实例独立计数）
 * 
 * 注意：本地限流在多实例场景下不够精确，但能提供基础保护
 */
@Slf4j
@Component
public class FallbackRateLimitFilter implements GlobalFilter, Ordered {

    private final ReactiveStringRedisTemplate redisTemplate;
    
    // 本地限流计数器：key=IP地址, value=请求计数器
    private final ConcurrentHashMap<String, SlidingWindowCounter> localCounters = new ConcurrentHashMap<>();
    
    // Redis状态标记
    private volatile boolean redisAvailable = true;
    
    /**
     * 获取当前Redis可用状态（供监控端点使用）
     */
    public boolean isRedisAvailable() {
        return redisAvailable;
    }
    
    // 上次检查时间
    private volatile long lastCheckTime = 0;
    
    // Redis健康检查间隔（毫秒）
    private static final long CHECK_INTERVAL_MS = 5000; // 5秒检查一次
    
    // Redis超时时间
    private static final Duration REDIS_TIMEOUT = Duration.ofMillis(2000);
    
    // 本地限流配置（比Redis限流更严格，因为是多实例独立计数）
    private static final int FALLBACK_RATE_PER_SECOND = 10; // 每个IP每秒10个请求（单实例）
    private static final int FALLBACK_WINDOW_SIZE_MS = 1000; // 滑动窗口大小

    public FallbackRateLimitFilter(ReactiveStringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
        // 启动时立即检查一次Redis状态
        checkRedisHealthImmediately();
    }

    /**
     * 启动时立即检查Redis状态（同步阻塞）
     */
    private void checkRedisHealthImmediately() {
        try {
            // 尝试读取健康检查key
            String value = redisTemplate.opsForValue().get("gateway:health:check")
                .timeout(REDIS_TIMEOUT)
                .block(); // 阻塞等待结果
            
            // 如果key不存在，创建一个（用于后续健康检查）
            if (value == null) {
                redisTemplate.opsForValue().set("gateway:health:check", "ok");
                log.info("✅ 启动时Redis检查通过，已创建健康检查key");
            } else {
                log.info("✅ 启动时Redis检查通过");
            }
            redisAvailable = true;
        } catch (Exception e) {
            log.warn("⚠️ 启动时Redis不可用，将使用本地限流: {}", e.getMessage());
            redisAvailable = false;
        }
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String clientIp = getClientIp(exchange);
        
        // 检查Redis健康状态
        checkRedisHealth();
        
        // 如果Redis不可用，启用本地兜底限流
        if (!redisAvailable) {
            return applyLocalRateLimit(exchange, chain, clientIp);
        }
        
        // Redis正常，继续执行后续过滤器（包括RequestRateLimiter）
        return chain.filter(exchange);
    }

    /**
     * 检查Redis健康状态
     */
    private void checkRedisHealth() {
        long now = System.currentTimeMillis();
        if (now - lastCheckTime < CHECK_INTERVAL_MS) {
            return; // 未到检查间隔，使用缓存状态
        }
        
        lastCheckTime = now;
        
        // 异步检查Redis连接
        redisTemplate.opsForValue().get("gateway:health:check")
            .timeout(REDIS_TIMEOUT)
            .subscribe(
                value -> {
                    if (!redisAvailable) {
                        log.info("✅ Redis连接已恢复，切换回Redis限流模式");
                        redisAvailable = true;
                        // 清理本地计数器，释放内存
                        localCounters.clear();
                        log.info("已清理 {} 个本地限流计数器", localCounters.size());
                    }
                },
                error -> {
                    if (redisAvailable) {
                        log.error("❌ Redis连接失败: {}，启用本地限流兜底", error.getMessage());
                        redisAvailable = false;
                    }
                }
            );
    }

    /**
     * 应用本地限流（滑动窗口算法）
     */
    private Mono<Void> applyLocalRateLimit(ServerWebExchange exchange, 
                                           GatewayFilterChain chain, 
                                           String clientIp) {
        SlidingWindowCounter counter = localCounters.computeIfAbsent(clientIp, 
            k -> new SlidingWindowCounter(FALLBACK_RATE_PER_SECOND, FALLBACK_WINDOW_SIZE_MS));
        
        if (counter.tryAcquire()) {
            // 允许请求，添加降级标记头
            exchange.getResponse().getHeaders().add("X-RateLimit-Fallback", "local-memory");
            exchange.getResponse().getHeaders().add("X-RateLimit-Remaining", 
                String.valueOf(counter.getRemaining()));
            
            log.debug("本地限流放行 - IP: {}, 剩余: {}", clientIp, counter.getRemaining());
            return chain.filter(exchange);
        } else {
            // 拒绝请求
            log.warn("本地限流拦截 - IP: {}, 当前计数: {}", clientIp, counter.getCount());
            
            exchange.getResponse().setStatusCode(HttpStatus.TOO_MANY_REQUESTS);
            exchange.getResponse().getHeaders().add("X-RateLimit-Fallback", "local-memory");
            exchange.getResponse().getHeaders().add("X-RateLimit-Remaining", "0");
            exchange.getResponse().getHeaders().add("Retry-After", "1");
            
            return exchange.getResponse().setComplete();
        }
    }

    /**
     * 获取客户端IP地址
     */
    private String getClientIp(ServerWebExchange exchange) {
        String ip = exchange.getRequest().getHeaders().getFirst("X-Forwarded-For");
        if (ip != null && !ip.isEmpty()) {
            // X-Forwarded-For可能包含多个IP，取第一个
            return ip.split(",")[0].trim();
        }
        
        ip = exchange.getRequest().getHeaders().getFirst("X-Real-IP");
        if (ip != null && !ip.isEmpty()) {
            return ip;
        }
        
        // 直接获取远程地址
        if (exchange.getRequest().getRemoteAddress() != null) {
            return exchange.getRequest().getRemoteAddress().getAddress().getHostAddress();
        }
        
        return "unknown";
    }

    @Override
    public int getOrder() {
        // 在RequestRateLimiter之前执行，用于判断是否启用本地限流
        return -2; 
    }

    /**
     * 滑动窗口计数器（线程安全）
     */
    private static class SlidingWindowCounter {
        private final int maxRequests;
        private final long windowSizeMs;
        private final AtomicLong count;
        private volatile long windowStart;

        public SlidingWindowCounter(int maxRequests, long windowSizeMs) {
            this.maxRequests = maxRequests;
            this.windowSizeMs = windowSizeMs;
            this.count = new AtomicLong(0);
            this.windowStart = System.currentTimeMillis();
        }

        public synchronized boolean tryAcquire() {
            long now = System.currentTimeMillis();
            
            // 如果窗口过期，重置计数器
            if (now - windowStart >= windowSizeMs) {
                windowStart = now;
                count.set(0);
            }
            
            // 检查是否超过限制
            if (count.get() < maxRequests) {
                count.incrementAndGet();
                return true;
            }
            
            return false;
        }

        public long getCount() {
            // 检查窗口是否过期
            long now = System.currentTimeMillis();
            if (now - windowStart >= windowSizeMs) {
                return 0;
            }
            return count.get();
        }

        public int getRemaining() {
            long currentCount = getCount();
            return Math.max(0, maxRequests - (int) currentCount);
        }
    }
}
