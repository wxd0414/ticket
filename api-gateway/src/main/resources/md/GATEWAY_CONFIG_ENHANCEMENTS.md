# API Gateway 配置增强指南

## 📋 可添加的配置项

### 1. ⏱️ 超时配置（重要！）

防止后端服务响应慢导致网关连接堆积：

```yaml
spring:
  cloud:
    gateway:
      # 全局超时配置
      httpclient:
        connect-timeout: 5000      # 连接超时：5秒
        response-timeout: 30s      # 响应超时：30秒
        
      # 针对特定路由的超时配置
      routes:
        - id: base-service
          uri: lb://base-service
          predicates:
            - Path=/api/auth/**
          metadata:
            response-timeout: 10000  # 该路由10秒超时
            connect-timeout: 3000    # 该路由3秒连接超时
```

**为什么需要**：
- 避免慢接口拖垮整个网关
- 快速失败，提升用户体验
- 防止连接池耗尽

---

### 2. 🔄 重试配置

自动重试失败的请求：

```yaml
spring:
  cloud:
    gateway:
      routes:
        - id: order-center
          uri: lb://order-center
          predicates:
            - Path=/api/orders/**
          filters:
            - name: Retry
              args:
                retries: 3              # 最多重试3次
                statuses: BAD_GATEWAY   # 502时重试
                methods: GET            # 仅GET请求重试（幂等）
                backoff:
                  firstBackoff: 100ms   # 首次退避100ms
                  maxBackoff: 1000ms    # 最大退避1秒
                  factor: 2             # 退避因子（指数增长）
```

**注意**：
- ✅ POST/PUT/DELETE 不要自动重试（非幂等）
- ✅ 仅对网络错误或服务不可用时重试
- ✅ 设置合理的退避策略，避免雪崩

---

### 3. 🛡️ 熔断降级配置

使用 Resilience4j 实现熔断：

**pom.xml 添加依赖**：
```xml
<dependency>
    <groupId>org.springframework.cloud</groupId>
    <artifactId>spring-cloud-starter-circuitbreaker-reactor-resilience4j</artifactId>
</dependency>
```

**配置**：
```yaml
spring:
  cloud:
    gateway:
      routes:
        - id: order-center
          uri: lb://order-center
          predicates:
            - Path=/api/orders/**
          filters:
            - name: CircuitBreaker
              args:
                name: orderCenterCircuitBreaker
                fallbackUri: forward:/fallback/order-center
                
resilience4j:
  circuitbreaker:
    instances:
      orderCenterCircuitBreaker:
        failure-rate-threshold: 50      # 失败率50%触发熔断
        wait-duration-in-open-state: 10s # 熔断后等待10秒
        sliding-window-size: 10         # 滑动窗口大小
        minimum-number-of-calls: 5      # 最小调用次数
        slow-call-duration-threshold: 3s # 慢调用阈值3秒
        slow-call-rate-threshold: 80    # 慢调用率80%
```

**降级接口**：
```java
@RestController
public class FallbackController {
    
    @GetMapping("/fallback/order-center")
    public ResponseEntity<Map<String, Object>> orderCenterFallback() {
        Map<String, Object> result = new HashMap<>();
        result.put("code", 503);
        result.put("message", "订单服务暂时不可用，请稍后重试");
        return ResponseEntity.status(503).body(result);
    }
}
```

---

### 4. 📊 请求/响应头处理

```yaml
spring:
  cloud:
    gateway:
      default-filters:
        # 添加请求头
        - AddRequestHeader=X-Gateway-Timestamp, %{T}
        - AddRequestHeader=X-Request-Start, %{yyyy-MM-dd HH:mm:ss}t
        
        # 移除敏感请求头
        - RemoveRequestHeader=Cookie
        
        # 添加响应头
        - AddResponseHeader=X-Response-Time, %{T}
        - AddResponseHeader=X-Frame-Options, DENY
        - AddResponseHeader=X-Content-Type-Options, nosniff
        - AddResponseHeader=Strict-Transport-Security, max-age=31536000; includeSubDomains
        
        # 去重响应头（解决CORS重复问题）
        - DedupeResponseHeader=Access-Control-Allow-Credentials Access-Control-Allow-Origin
```

---

### 5. 🔒 安全配置

### 5.1 IP 黑白名单

```yaml
spring:
  cloud:
    gateway:
      routes:
        - id: admin-service
          uri: lb://admin-service
          predicates:
            - Path=/api/admin/**
            - RemoteAddr=192.168.1.0/24,10.0.0.0/8  # 只允许内网访问
```

### 5.2 请求大小限制

```yaml
spring:
  cloud:
    gateway:
      default-filters:
        - name: RequestSize
          args:
            maxSize: 10485760  # 10MB
```

---

### 6. 📝 请求/响应体修改

### 6.1 请求体重写

```yaml
spring:
  cloud:
    gateway:
      routes:
        - id: rewrite-route
          uri: lb://backend-service
          predicates:
            - Path=/api/**
          filters:
            - RewriteRequestBody
            - ModifyRequestBody=application/json,application/json,@ModifyRequestBean
```

**Java Bean**：
```java
@Component
public class ModifyRequestBean implements RewriteFunction<String, String> {
    @Override
    public Publisher<String> apply(ServerWebExchange exchange, String body) {
        // 修改请求体
        return Mono.just(body.toUpperCase());
    }
}
```

### 6.2 路径重写

```yaml
spring:
  cloud:
    gateway:
      routes:
        - id: path-rewrite
          uri: lb://backend-service
          predicates:
            - Path=/api/v1/**
          filters:
            - RewritePath=/api/v1/(?<segment>.*), /$\{segment}
            # /api/v1/users → /users
```

---

### 7. 🎯 流量控制增强

### 7.1 基于用户ID限流

```java
@Bean("userKeyResolver")
public KeyResolver userKeyResolver() {
    return exchange -> {
        String userId = exchange.getRequest().getHeaders().getFirst("X-User-Id");
        return Mono.just(userId != null ? userId : "anonymous");
    };
}
```

### 7.2 基于API路径限流

```java
@Bean("pathKeyResolver")
public KeyResolver pathKeyResolver() {
    return exchange -> Mono.just(
        exchange.getRequest().getPath().value()
    );
}
```

---

### 8. 📈 监控指标增强

```yaml
management:
  metrics:
    export:
      prometheus:
        enabled: true
    tags:
      application: ${spring.application.name}
      environment: ${spring.profiles.active}
      
  endpoints:
    web:
      exposure:
        include: health,info,gateway,metrics,prometheus,circuitbreakers,threaddump
        
  endpoint:
    gateway:
      enabled: true
      
# 自定义指标
gateway:
  metrics:
    enabled: true
    tags:
      - route-id
      - status-code
```

---

### 9. 🗂️ 缓存配置

减少后端压力：

```yaml
spring:
  cloud:
    gateway:
      routes:
        - id: cacheable-route
          uri: lb://backend-service
          predicates:
            - Path=/api/products/**
          filters:
            - name: CacheRequestBody
              args:
                bodyClass: java.lang.String
          metadata:
            response-timeout: 5000
            
# Redis缓存配置
spring:
  cache:
    type: redis
    redis:
      time-to-live: 600000  # 10分钟
      key-prefix: "gateway:cache:"
```

---

### 10. 🔍 链路追踪

集成 Sleuth + Zipkin：

**pom.xml**：
```xml
<dependency>
    <groupId>org.springframework.cloud</groupId>
    <artifactId>spring-cloud-starter-sleuth</artifactId>
</dependency>
<dependency>
    <groupId>org.springframework.cloud</groupId>
    <artifactId>spring-cloud-sleuth-zipkin</artifactId>
</dependency>
```

**配置**：
```yaml
spring:
  sleuth:
    sampler:
      probability: 1.0  # 100%采样
  zipkin:
    base-url: http://localhost:9411
    sender:
      type: web
```

---

### 11. 🌐 WebSocket 支持

```yaml
spring:
  cloud:
    gateway:
      routes:
        - id: websocket-route
          uri: ws://websocket-service:8080
          predicates:
            - Path=/ws/**
```

---

### 12. 📦 灰度发布/金丝雀部署

基于header路由：

```yaml
spring:
  cloud:
    gateway:
      routes:
        # 新版本（20%流量）
        - id: order-v2
          uri: lb://order-center-v2
          predicates:
            - Path=/api/orders/**
            - Header=X-Version, v2
          order: 1  # 优先级高
          
        # 旧版本（80%流量）
        - id: order-v1
          uri: lb://order-center-v1
          predicates:
            - Path=/api/orders/**
          order: 2  # 优先级低
```

---

### 13. 🔐 JWT 验证增强

在现有 JWT 过滤器基础上添加：

```yaml
gateway:
  jwt:
    secret: ${JWT_SECRET:your-secret-key}
    expiration: 86400000  # 24小时
    refresh-expiration: 604800000  # 7天
    whitelist:
      - /api/auth/login
      - /api/auth/register
      - /actuator/health
```

---

### 14. 📊 速率限制响应优化

自定义 429 响应：

```java
@Component
@Order(-1)
public class RateLimitExceptionHandler implements ErrorWebExceptionHandler {
    
    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable ex) {
        if (ex instanceof DeniedByRateLimiterException) {
            exchange.getResponse().setStatusCode(HttpStatus.TOO_MANY_REQUESTS);
            exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
            
            Map<String, Object> error = new HashMap<>();
            error.put("code", 429);
            error.put("message", "请求过于频繁，请稍后重试");
            error.put("retryAfter", 1);
            
            DataBuffer buffer = exchange.getResponse()
                .bufferFactory()
                .wrap(JSON.toJSONString(error).getBytes());
                
            return exchange.getResponse().writeWith(Mono.just(buffer));
        }
        return Mono.error(ex);
    }
}
```

---

## 🎯 推荐配置组合

### 开发环境
```yaml
spring:
  cloud:
    gateway:
      httpclient:
        connect-timeout: 5000
        response-timeout: 30s
      default-filters:
        - DedupeResponseHeader=Access-Control-Allow-Credentials Access-Control-Allow-Origin
      routes:
        # ... 你的路由配置
```

### 生产环境
```yaml
spring:
  cloud:
    gateway:
      httpclient:
        connect-timeout: 3000
        response-timeout: 10s
      default-filters:
        - DedupeResponseHeader=Access-Control-Allow-Credentials Access-Control-Allow-Origin
        - AddResponseHeader=X-Frame-Options, DENY
        - AddResponseHeader=X-Content-Type-Options, nosniff
      routes:
        - id: order-center
          uri: lb://order-center
          predicates:
            - Path=/api/orders/**
          metadata:
            response-timeout: 5000
          filters:
            - name: Retry
              args:
                retries: 2
                statuses: BAD_GATEWAY
                methods: GET
            - name: CircuitBreaker
              args:
                name: orderCenterCircuitBreaker
                fallbackUri: forward:/fallback/order-center
```

---

## 📝 注意事项

1. **超时时间**：网关超时 < 后端超时
2. **重试策略**：仅幂等请求（GET）可重试
3. **熔断阈值**：根据业务容忍度调整
4. **限流粒度**：IP、用户、API 多维度组合
5. **监控告警**：必须配置，及时发现问题
6. **日志级别**：生产环境 WARN，问题排查时临时改 DEBUG

需要我帮你实现其中某个配置吗？
