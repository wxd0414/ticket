# Gateway 熔断降级配置说明

## ✅ 已完成的配置

### 1. 添加依赖
在 `pom.xml` 中添加了 Resilience4j 支持：
```xml
<dependency>
    <groupId>org.springframework.cloud</groupId>
    <artifactId>spring-cloud-starter-circuitbreaker-reactor-resilience4j</artifactId>
</dependency>
```

### 2. 创建降级Controller
[FallbackController.java](file:///D:/project/ticket/api-gateway/src/main/java/com/example/ticket/gateway/controller/FallbackController.java)

提供三个降级接口：
- `/fallback/base-service` - Base Service 降级
- `/fallback/order-center` - Order Center 降级
- `/fallback/default` - 通用降级

### 3. 路由配置
在 `application-dev.yml` 中为每个路由添加了 CircuitBreaker 过滤器：

```yaml
filters:
  - name: CircuitBreaker
    args:
      name: baseServiceCircuitBreaker
      fallbackUri: forward:/fallback/base-service
```

### 4. 熔断规则配置

**Base Service 熔断器**：
- 失败率阈值：50%
- 熔断后等待：10秒
- 滑动窗口：10次请求
- 最小调用次数：5次
- 慢调用阈值：3秒
- 慢调用率阈值：80%
- 半开状态试探：3次

**Order Center 熔断器**：
- 同上配置

**超时配置**：
- Base Service：5秒
- Order Center：10秒

## 🎯 熔断器工作原理

### 三种状态

```
1. CLOSED（关闭）- 正常状态
   ├─ 请求正常通过
   ├─ 统计失败率
   └─ 失败率 > 50% → 转为 OPEN

2. OPEN（打开）- 熔断状态
   ├─ 直接拒绝请求
   ├─ 快速返回降级响应
   ├─ 等待10秒
   └─ 10秒后 → 转为 HALF_OPEN

3. HALF_OPEN（半开）- 试探状态
   ├─ 允许3次试探请求
   ├─ 全部成功 → 转为 CLOSED（恢复）
   └─ 有失败 → 转为 OPEN（继续熔断）
```

### 触发条件

满足以下任一条件会触发熔断：

1. **失败率过高**：最近10次请求中，失败率 ≥ 50%
2. **慢调用过多**：最近10次请求中，超过3秒的慢调用率 ≥ 80%

### 降级响应示例

```json
{
  "code": 503,
  "message": "认证服务暂时不可用，请稍后重试",
  "timestamp": 1703123456789,
  "service": "base-service"
}
```

## 🧪 测试方法

### 测试1：正常情况

```bash
# 确保后端服务正常运行
curl http://localhost:8081/api/auth/login
# 应该正常返回
```

### 测试2：模拟服务故障

```bash
# 1. 停止 base-service 服务
# 2. 连续发送请求
for i in {1..10}; do
  curl -s http://localhost:8081/api/auth/login | jq .
done

# 预期结果：
# - 前5次：连接失败或超时
# - 第6次开始：触发熔断，返回503降级响应
# - 响应包含："message": "认证服务暂时不可用，请稍后重试"
```

### 测试3：查看熔断器状态

```bash
# 查看所有熔断器状态
curl http://localhost:8081/actuator/circuitbreakers

# 查看具体熔断器详情
curl http://localhost:8081/actuator/circuitbreakers/baseServiceCircuitBreaker

# 返回示例：
{
  "name": "baseServiceCircuitBreaker",
  "state": "OPEN",  // CLOSED / OPEN / HALF_OPEN
  "failureRate": 60.5,
  "slowCallRate": 0,
  "bufferedCalls": 10,
  "failedCalls": 6,
  "slowCalls": 0
}
```

### 测试4：监控指标

```bash
# Prometheus 指标
curl http://localhost:8081/actuator/prometheus | grep resilience4j

# 关键指标：
# resilience4j_circuitbreaker_state - 熔断器状态
# resilience4j_circuitbreaker_failure_rate - 失败率
# resilience4j_circuitbreaker_slow_call_rate - 慢调用率
# resilience4j_circuitbreaker_buffered_calls - 缓冲调用数
```

## 📊 监控与告警

### 关键指标

| 指标 | 说明 | 告警阈值 |
|------|------|---------|
| `circuitbreaker_state` | 熔断器状态 | OPEN持续>1分钟 |
| `failure_rate` | 失败率 | >50% |
| `slow_call_rate` | 慢调用率 | >80% |
| `not_permitted_calls` | 被拒绝的请求数 | 突增 |

### Grafana 面板示例

```promql
# 熔断器状态
resilience4j_circuitbreaker_state{name="baseServiceCircuitBreaker"}

# 失败率趋势
resilience4j_circuitbreaker_failure_rate{name="baseServiceCircuitBreaker"}

# 每秒被拒绝的请求数
rate(resilience4j_circuitbreaker_not_permitted_calls_total[1m])
```

## ⚙️ 调优建议

### 开发环境（当前配置）

```yaml
failure-rate-threshold: 50        # 较宽松，方便测试
wait-duration-in-open-state: 10s  # 较短，快速恢复
sliding-window-size: 10           # 较小，快速响应
minimum-number-of-calls: 5        # 较少，快速触发
```

### 生产环境（建议）

```yaml
failure-rate-threshold: 60        # 更严格，避免误触发
wait-duration-in-open-state: 30s  # 更长，给后端恢复时间
sliding-window-size: 100          # 更大，统计更准确
minimum-number-of-calls: 20       # 更多，避免样本不足
slow-call-duration-threshold: 5s  # 根据实际RT调整
permitted-number-of-calls-in-half-open-state: 5  # 更多试探
```

### 高流量场景

```yaml
failure-rate-threshold: 70
wait-duration-in-open-state: 60s
sliding-window-size: 1000
minimum-number-of-calls: 100
time-unit: SECONDS
```

## 🔍 日志分析

### 关键日志

```
# 熔断触发
WARN  - ⚠️ Base Service 触发熔断降级

# 状态变化（需要开启DEBUG日志）
DEBUG - CircuitBreaker 'baseServiceCircuitBreaker' changed state from CLOSED to OPEN
DEBUG - CircuitBreaker 'baseServiceCircuitBreaker' changed state from OPEN to HALF_OPEN
DEBUG - CircuitBreaker 'baseServiceCircuitBreaker' changed state from HALF_OPEN to CLOSED
```

### 开启详细日志

```yaml
logging:
  level:
    io.github.resilience4j: DEBUG
    org.springframework.cloud.circuitbreaker: DEBUG
```

## 💡 最佳实践

### 1. 熔断 + 限流组合使用

```yaml
filters:
  - name: CircuitBreaker      # 先熔断
    args:
      name: xxx
      fallbackUri: forward:/fallback/xxx
  - name: RequestRateLimiter  # 再限流
    args:
      rate-limiter: "#{@xxxRateLimiter}"
      key-resolver: "#{@ipKeyResolver}"
```

**顺序很重要**：
- 熔断在前：快速失败，保护后端
- 限流在后：控制流量，防止过载

### 2. 不同服务不同策略

| 服务类型 | 失败率阈值 | 等待时间 | 原因 |
|---------|-----------|---------|------|
| 核心服务 | 40-50% | 20-30s | 快速保护，谨慎恢复 |
| 一般服务 | 50-60% | 10-20s | 平衡可用性与稳定性 |
| 非核心服务 | 60-70% | 30-60s | 容忍度高，减少误触发 |

### 3. 降级响应要友好

✅ 好的降级响应：
```json
{
  "code": 503,
  "message": "订单服务繁忙，预计10秒后恢复",
  "retryAfter": 10
}
```

❌ 不好的降级响应：
```json
{
  "error": "Service Unavailable"
}
```

### 4. 监控告警要及时

- 熔断触发时立即告警
- 持续熔断超过1分钟升级告警
- 分析根本原因，不要只依赖熔断

## 🐛 常见问题

### Q1: 熔断器一直不触发？

检查：
1. 请求量是否达到 `minimum-number-of-calls`
2. 失败率计算是否正确（异常才算失败）
3. 日志中是否有状态变化

### Q2: 熔断后不恢复？

检查：
1. 后端服务是否真的恢复了
2. `wait-duration-in-open-state` 是否太短
3. 半开状态的试探请求是否成功

### Q3: 频繁触发熔断？

调整：
1. 提高 `failure-rate-threshold`
2. 增大 `sliding-window-size`
3. 增加 `minimum-number-of-calls`
4. 检查后端服务健康状况

### Q4: 如何临时禁用熔断？

注释掉路由中的 CircuitBreaker filter：
```yaml
filters:
  # - name: CircuitBreaker  # 临时禁用
  #   args:
  #     name: xxx
  #     fallbackUri: forward:/fallback/xxx
```

## 📝 总结

✅ **已完成**：
- Resilience4j 依赖已添加
- 降级Controller已创建
- 路由熔断配置已完成
- 熔断规则已配置
- 监控端点已开放

🎯 **下一步**：
1. 刷新 Maven 依赖
2. 重启应用
3. 测试熔断功能
4. 配置监控告警
5. 根据实际运行情况调优参数

需要我帮你测试或调整配置吗？
