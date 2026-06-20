package com.example.ticket.gateway.controller;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.util.HashMap;
import java.util.Map;

/**
 * 熔断降级处理Controller
 * 当后端服务不可用时，返回友好的降级响应
 */
@Slf4j
@RestController
@RequestMapping("/fallback")
public class FallbackController {

    /**
     * Base Service 降级处理
     */
    @GetMapping("/base-service")
    public Mono<ResponseEntity<Map<String, Object>>> baseServiceFallback() {
        log.warn("⚠️ Base Service 触发熔断降级");
        
        Map<String, Object> result = new HashMap<>();
        result.put("code", 503);
        result.put("message", "认证服务暂时不可用，请稍后重试");
        result.put("timestamp", System.currentTimeMillis());
        result.put("service", "base-service");
        
        return Mono.just(ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(result));
    }

    /**
     * Order Center 降级处理
     */
    @GetMapping("/order-center")
    public Mono<ResponseEntity<Map<String, Object>>> orderCenterFallback() {
        log.warn("⚠️ Order Center 触发熔断降级");
        
        Map<String, Object> result = new HashMap<>();
        result.put("code", 503);
        result.put("message", "订单服务暂时不可用，请稍后重试");
        result.put("timestamp", System.currentTimeMillis());
        result.put("service", "order-center");
        
        return Mono.just(ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(result));
    }

    /**
     * 通用降级处理
     */
    @GetMapping("/default")
    public Mono<ResponseEntity<Map<String, Object>>> defaultFallback() {
        log.warn("⚠️ 触发默认熔断降级");
        
        Map<String, Object> result = new HashMap<>();
        result.put("code", 503);
        result.put("message", "服务暂时不可用，请稍后重试");
        result.put("timestamp", System.currentTimeMillis());
        
        return Mono.just(ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(result));
    }
}
