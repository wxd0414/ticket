package com.example.ticket.gateway.filter;

import com.example.ticket.gateway.util.DesensitizationUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.InetSocketAddress;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 全局日志过滤器 - 记录所有经过网关的请求和响应
 */
@Slf4j
@Component
public class LoggingGlobalFilter implements GlobalFilter, Ordered {
    
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");
    
    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        
        // 获取请求信息
        String path = request.getPath().toString();
        String method = request.getMethod().toString();
        InetSocketAddress remoteAddress = request.getRemoteAddress();
        String ip = remoteAddress != null && remoteAddress.getAddress() != null ? 
                   remoteAddress.getAddress().getHostAddress() : "unknown";
        String queryString = request.getURI().getQuery();
        HttpHeaders headers = request.getHeaders();
        
        // 记录请求详细信息
        log.info("\n" +
                "╔═══════════════════════════════════════════════════════════╗\n" +
                "║              🌐 API Gateway 请求日志                      ║\n" +
                "╠═══════════════════════════════════════════════════════════╣\n" +
                "║ 时间: {}\n" +
                "║ 方法: {}\n" +
                "║ 路径: {}\n" +
                "║ IP:   {}\n" +
                "║ 查询: {}\n" +
                "║ UA:   {}\n" +
                "╚═══════════════════════════════════════════════════════════╝",
                LocalDateTime.now().format(FORMATTER),
                method,
                path,
                ip,
                queryString != null ? queryString : "-",
                headers.getFirst("User-Agent")
        );
        
        // 记录关键请求头(对敏感信息进行脱敏)
        if (log.isDebugEnabled()) {
            log.debug("请求头信息:");
            headers.forEach((key, value) -> {
                String displayValue = value.toString();
                // 对 Authorization 头进行脱敏
                if ("Authorization".equalsIgnoreCase(key)) {
                    displayValue = DesensitizationUtil.desensitizeAuthHeader(value.toString());
                }
                log.debug("  {} = {}", key, displayValue);
            });
        }
        
        long startTime = System.currentTimeMillis();
        
        return chain.filter(exchange).then(Mono.fromRunnable(() -> {
            long endTime = System.currentTimeMillis();
            long duration = endTime - startTime;
            int statusCode = exchange.getResponse().getStatusCode() != null ? 
                           exchange.getResponse().getStatusCode().value() : 0;
            
            // 记录响应信息
            log.info("\n" +
                    "╔═══════════════════════════════════════════════════════════╗\n" +
                    "║              📤 API Gateway 响应日志                      ║\n" +
                    "╠═══════════════════════════════════════════════════════════╣\n" +
                    "║ 方法: {}\n" +
                    "║ 路径: {}\n" +
                    "║ 状态码: {}\n" +
                    "║ 耗时:   {} ms\n" +
                    "╚═══════════════════════════════════════════════════════════╝",
                    method,
                    path,
                    statusCode,
                    duration
            );
            
            // 性能警告
            if (duration > 1000) {
                log.warn("⚠️  慢请求警告: {} {} 耗时 {}ms", method, path, duration);
            }
        }));
    }
    
    @Override
    public int getOrder() {
        return -1; // 最高优先级
    }
}
