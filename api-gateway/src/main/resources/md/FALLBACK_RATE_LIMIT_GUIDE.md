# Gateway 限流兜底方案说明

## 📋 架构设计

### 双层限流保护

```
请求 → FallbackRateLimitFilter (检查Redis状态)
       ├─ Redis正常 → RequestRateLimiter (基于Redis，精确限流)
       └─ Redis故障 → 本地内存限流 (兜底保护)
```

## 🔧 实现原理

### 1. Redis 限流（主方案）✅

**配置位置**: [RateLimiterConfig.java](file:///D:/project/ticket/api-gateway/src/main/java/com/example/ticket/gateway/config/RateLimiterConfig.java)

- **优势**: 
  - 多实例共享计数器，精确控制
  - 支持分布式环境
  - 可持久化
  
- **限流器**:
  - `authRateLimiter`: 5 req/s/IP（认证服务）
  - `orderRateLimiter`: 20 req/s/IP（订单服务）

### 2. 本地内存限流（兜底方案）🛡️

**配置位置**: [FallbackRateLimitFilter.java](file:///D:/project/ticket/api-gateway/src/main/java/com/example/ticket/gateway/filter/FallbackRateLimitFilter.java)

- **触发条件**: Redis 连接失败或超时
- **算法**: 滑动窗口计数器
- **限流阈值**: 10 req/s/IP（单实例）
- **特点**:
  - ✅ 无需外部依赖
  - ✅ 自动降级和恢复
  - ⚠️ 多实例下不够精确（每个实例独立计数）
  - ⚠️ 重启后计数器清零

## 🎯 工作流程

### 场景1: Redis 正常

```
1. FallbackRateLimitFilter 检查 Redis 健康状态（每5秒一次）
2. Redis 可用 → 放行请求
3. RequestRateLimiter 执行 Redis 限流
4. 返回响应
```

### 场景2: Redis 故障

```
1. FallbackRateLimitFilter 检测 Redis 连接失败
2. 切换 redisAvailable = false
3. 启用本地内存限流
4. 对每个IP进行滑动窗口计数
5. 超过阈值返回 429
6. 添加响应头: X-RateLimit-Fallback: local-memory
```

### 场景3: Redis 恢复

```
1. FallbackRateLimitFilter 检测到 Redis 恢复
2. 切换 redisAvailable = true
3. 清理本地计数器（释放内存）
4. 日志记录: "Redis连接已恢复，切换回Redis限流模式"
5. 后续请求使用 Redis 限流
```

## 📊 多实例场景分析

### 假设部署 3 个 Gateway 实例

| 指标 | Redis限流 | 本地限流（兜底） |
|------|----------|----------------|
| **计数器存储** | 共享Redis | 各实例独立内存 |
| **精确度** | 100% | ~33%（3实例时） |
| **用户A访问12次** | 正确拦截（>10） | 可能不拦截（每实例4次） |
| **保护作用** | 精确保护 | 基础保护 |
| **适用场景** | 正常运营 | 紧急降级 |

### 为什么还要本地限流？

虽然不够精确，但在 Redis 彻底不可用时：
1. **防止完全无保护**: 有总比没有好
2. **抵挡明显攻击**: 单个IP每秒几百次请求仍会被拦截
3. **争取修复时间**: 为运维团队修复Redis争取时间
4. **降低负载**: 减少后端服务压力

## 🔍 监控与告警

### 关键指标

```bash
# 1. 检查当前限流模式
curl -I http://localhost:8081/api/orders/list
# 响应头中包含:
# X-RateLimit-Fallback: local-memory  (本地限流模式)
# 或无此头部                      (Redis限流模式)

# 2. 查看日志
grep "Redis连接失败" /var/log/api-gateway/gateway.log
grep "本地限流拦截" /var/log/api-gateway/gateway.log
```

### 告警规则建议

```yaml
# Prometheus 告警规则示例
groups:
  - name: gateway-alerts
    rules:
      # Redis连接失败告警
      - alert: RedisConnectionFailed
        expr: gateway_redis_available == 0
        for: 1m
        labels:
          severity: critical
        annotations:
          summary: "Gateway Redis连接失败，已切换到本地限流"
          
      # 本地限流触发频率过高
      - alert: FallbackRateLimitTriggered
        expr: rate(gateway_fallback_rate_limit_total[5m]) > 10
        for: 2m
        labels:
          severity: warning
        annotations:
          summary: "本地限流频繁触发，可能存在攻击或Redis故障"
```

## ⚙️ 配置调优

### 调整本地限流阈值

编辑 [FallbackRateLimitFilter.java](file:///D:/project/ticket/api-gateway/src/main/java/com/example/ticket/gateway/filter/FallbackRateLimitFilter.java):

```java
// 第47-48行
private static final int FALLBACK_RATE_PER_SECOND = 10; // 调整此值
private static final int FALLBACK_WINDOW_SIZE_MS = 1000;
```

**建议值**:
- 单实例部署: 10-20 req/s
- 3实例部署: 5-10 req/s（更严格，补偿多实例问题）
- 5实例部署: 3-5 req/s

### 调整健康检查间隔

```java
// 第41行
private static final long CHECK_INTERVAL_MS = 5000; // 默认5秒
```

**建议**:
- 开发环境: 10秒（减少日志）
- 生产环境: 5秒（快速感知）
- 高敏感场景: 2-3秒

## 🧪 测试方法

### 测试1: 验证Redis限流

```bash
# 确保Redis正常运行
redis-cli ping  # 应返回 PONG

# 快速发送请求
for i in {1..15}; do
  curl -s -o /dev/null -w "%{http_code}\n" http://localhost:8081/api/auth/login
done

# 预期: 前10个返回200，后面返回429
```

### 测试2: 验证本地限流兜底

```bash
# 1. 停止Redis
sudo systemctl stop redis

# 2. 等待5秒（健康检查间隔）
sleep 5

# 3. 查看日志确认切换
tail -f /var/log/api-gateway/gateway.log | grep "本地限流"

# 4. 发送请求测试
for i in {1..15}; do
  curl -s -o /dev/null -w "%{http_code}\n" http://localhost:8081/api/orders/list
done

# 5. 检查响应头
curl -I http://localhost:8081/api/orders/list
# 应包含: X-RateLimit-Fallback: local-memory

# 6. 恢复Redis
sudo systemctl start redis

# 7. 等待5秒，确认恢复
tail -f /var/log/api-gateway/gateway.log | grep "Redis连接已恢复"
```

## 📝 注意事项

### ⚠️ 重要提醒

1. **本地限流不是银弹**
   - 仅作为紧急兜底方案
   - 不能替代Redis限流的精确性
   - 多实例场景下效果有限

2. **内存管理**
   - 本地计数器会占用内存
   - 每个IP约占用100字节
   - 10万个不同IP约占用10MB
   - Redis恢复后会自动清理

3. **生产环境要求**
   - ✅ 必须部署Redis高可用（哨兵或集群）
   - ✅ 必须配置监控告警
   - ✅ 必须有运维应急预案
   - ❌ 不能依赖本地限流作为主要方案

4. **性能影响**
   - Redis健康检查每5秒一次，开销极小
   - 本地限流使用ConcurrentHashMap，性能优秀
   - 对正常请求延迟影响 < 1ms

## 🚀 部署检查清单

上线前确认：

- [ ] Redis哨兵/集群已部署并测试
- [ ] FallbackRateLimitFilter 已编译通过
- [ ] 日志级别配置正确（INFO或以上）
- [ ] 监控告警已配置
- [ ] 运维团队知晓降级机制
- [ ] 应急预案文档已准备
- [ ] 压测验证限流效果

## 🐛 常见问题

### Q1: 如何确认当前使用的是哪种限流模式？

查看响应头或日志：
```bash
curl -I http://localhost:8081/api/orders/list | grep X-RateLimit
```

### Q2: 本地限流会不会误杀正常用户？

有可能，但概率较低：
- 单实例10 req/s对正常用户足够
- 仅在Redis故障时启用
- 目标是保护系统，优先保证可用性

### Q3: 能否完全禁用本地限流？

可以，注释掉 `FallbackRateLimitFilter` 的 `@Component` 注解即可。但不推荐，会失去兜底保护。

### Q4: 本地限流的计数器会一直增长吗？

不会，滑动窗口算法会自动清理过期数据。但如果大量不同IP访问，会占用较多内存。Redis恢复后会全部清理。
