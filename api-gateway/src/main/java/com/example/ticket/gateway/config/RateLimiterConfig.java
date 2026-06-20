package com.example.ticket.gateway.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
import org.springframework.cloud.gateway.filter.ratelimit.RedisRateLimiter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import reactor.core.publisher.Mono;

/**
 * Gateway限流配置类（基于Redis）
 * 
 * 注意：
 * 1. 此配置依赖Redis，当Redis不可用时，FallbackRateLimitFilter会自动启用本地内存限流兜底
 * 2. Redis限流是多实例共享的，精确控制；本地限流是单实例独立计数，提供基础保护
 * 3. 生产环境务必保证Redis高可用（哨兵或集群模式）
 */
@Slf4j
@Configuration
public class RateLimiterConfig {

    /**
     * 按请求IP限流，Bean名称必须为 ipKeyResolver
     */
    @Bean("ipKeyResolver")
    @Primary
    public KeyResolver ipKeyResolver() {
        // 获取客户端真实IP作为限流key
        return exchange -> Mono.just(
                exchange.getRequest().getRemoteAddress().getAddress().getHostAddress()
        );
    }

    /**
     * 全局默认限流器配置
     * replenishRate: 令牌桶每秒填充平均速率（允许的平均QPS）
     * burstCapacity: 令牌桶的最大容量（允许的突发流量峰值）
     * requestedTokens: 每次请求消耗的令牌数（默认为1）
     */
    @Bean("defaultRateLimiter")
    @Primary
    public RedisRateLimiter defaultRateLimiter() {
        // 每个IP每秒允许10个请求，突发流量最多20个请求
        return new RedisRateLimiter(10, 20, 1);
    }

    /**
     * 认证服务限流器（更严格）
     * 用于登录、注册等敏感接口，防止暴力破解
     */
    @Bean("authRateLimiter")
    public RedisRateLimiter authRateLimiter() {
        // 每个IP每秒允许5个请求，突发流量最多10个请求
        return new RedisRateLimiter(5, 10, 1);
    }

    /**
     * 订单服务限流器（较宽松）
     * 用于订单查询等常规业务接口
     */
    @Bean("orderRateLimiter")
    public RedisRateLimiter orderRateLimiter() {
        // 每个IP每秒允许20个请求，突发流量最多40个请求
        return new RedisRateLimiter(20, 40, 1);
    }
}
