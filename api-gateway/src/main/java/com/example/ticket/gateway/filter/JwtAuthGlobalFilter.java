package com.example.ticket.gateway.filter;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import java.util.Arrays;
import java.util.List;

/**
 * JWT认证全局过滤器
 */
@Slf4j
@Component
public class JwtAuthGlobalFilter implements GlobalFilter, Ordered {
    
    // JWT密钥(与base-service保持一致)
    private static final String SECRET_KEY = "your-secret-key-for-jwt-token-generation-and-validation";
    private final SecretKey key;
    
    // 白名单路径(不需要认证)
    private static final List<String> WHITE_LIST = Arrays.asList(
            "/api/auth/login",      // 登录接口
            "/api/auth/register",   // 注册接口
            "/actuator/health",     // 健康检查
            "/druid/"               // Druid监控
    );
    
    public JwtAuthGlobalFilter() {
        this.key = Keys.hmacShaKeyFor(SECRET_KEY.getBytes());
    }
    
    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();
        
        log.debug("🔐 JWT认证过滤器 - 路径: {}", path);
        
        // 检查是否在白名单中
        if (isWhiteListPath(path)) {
            log.debug("✅ 白名单路径,跳过认证: {}", path);
            return chain.filter(exchange);
        }
        
        // 获取Token
        String token = extractToken(request);
        
        if (token == null || token.isEmpty()) {
            log.warn("❌ 未提供Token,拒绝访问: {}", path);
            return unauthorizedResponse(exchange.getResponse(), "未提供认证Token");
        }
        
        // 验证Token
        try {
            Claims claims = validateToken(token);
            
            // 从Token中提取用户信息
            Long userId = claims.get("userId", Long.class);
            String username = claims.getSubject();
            
            log.info("✅ Token验证成功 - 用户ID: {}, 用户名: {}", userId, username);
            
            // 将用户信息添加到请求头,传递给后端服务
            ServerHttpRequest modifiedRequest = request.mutate()
                    .header("X-User-Id", String.valueOf(userId))
                    .header("X-Username", username)
                    .build();
            
            // 继续过滤器链
            return chain.filter(exchange.mutate().request(modifiedRequest).build());
            
        } catch (Exception e) {
            log.error("❌ Token验证失败: {}, 路径: {}", e.getMessage(), path);
            return unauthorizedResponse(exchange.getResponse(), "无效的Token或Token已过期");
        }
    }
    
    /**
     * 检查路径是否在白名单中
     */
    private boolean isWhiteListPath(String path) {
        return WHITE_LIST.stream().anyMatch(path::startsWith);
    }
    
    /**
     * 从请求头中提取Token
     */
    private String extractToken(ServerHttpRequest request) {
        String authHeader = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            return authHeader.substring(7);
        }
        
        // 也支持从参数中获取(用于WebSocket等场景)
        String tokenParam = request.getQueryParams().getFirst("token");
        if (tokenParam != null && !tokenParam.isEmpty()) {
            return tokenParam;
        }
        
        return null;
    }
    
    /**
     * 验证并解析Token
     */
    private Claims validateToken(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(key)
                .build()
                .parseClaimsJws(token)
                .getBody();
    }
    
    /**
     * 返回401未授权响应
     */
    private Mono<Void> unauthorizedResponse(ServerHttpResponse response, String message) {
        response.setStatusCode(HttpStatus.UNAUTHORIZED);
        response.getHeaders().add("Content-Type", "application/json;charset=UTF-8");
        
        String jsonResponse = String.format(
                "{\"success\":false,\"message\":\"%s\",\"code\":401}",
                message
        );
        
        return response.writeWith(
                Mono.just(response.bufferFactory().wrap(jsonResponse.getBytes()))
        );
    }
    
    @Override
    public int getOrder() {
        // 设置为最高优先级,确保在其他过滤器之前执行
        return -100;
    }
}
