# API Gateway 环境配置说明

## 📁 配置文件结构

```
api-gateway/src/main/resources/
├── application.yml          # 主配置文件（通用配置）
├── application-dev.yml      # 开发环境配置
└── application-prod.yml     # 生产环境配置
```

## 🚀 启动方式

### 1. 开发环境（默认）
```bash
# 方式1：不指定profile，默认使用dev
java -jar api-gateway.jar

# 方式2：显式指定dev环境
java -jar api-gateway.jar --spring.profiles.active=dev

# 方式3：通过环境变量
export SPRING_PROFILES_ACTIVE=dev
java -jar api-gateway.jar
```

### 2. 生产环境
```bash
# 方式1：命令行参数
java -jar api-gateway.jar --spring.profiles.active=prod

# 方式2：环境变量
export SPRING_PROFILES_ACTIVE=prod
java -jar api-gateway.jar

# 方式3：JVM参数
java -Dspring.profiles.active=prod -jar api-gateway.jar
```

### 3. IDEA 中配置
在 Run/Debug Configuration 中设置：
- **Program arguments**: `--spring.profiles.active=dev`
- **Environment variables**: `SPRING_PROFILES_ACTIVE=dev`

## 🔧 环境差异对比

| 配置项 | 开发环境 (dev) | 生产环境 (prod) |
|--------|---------------|----------------|
| **Nacos地址** | 192.168.228.125:8848 | 可配置，支持集群 |
| **Nacos命名空间** | dev | prod |
| **Redis模式** | 单机 | 哨兵/集群 |
| **Redis密码** | 123456 | 强密码（环境变量） |
| **CORS配置** | 允许所有来源 (*) | 仅允许指定域名 |
| **日志级别** | DEBUG | WARN/INFO |
| **日志输出** | 控制台 | 文件 + 滚动策略 |
| **Actuator端点** | 全部开放 | 仅health,info,prometheus |
| **健康检查详情** | always | when-authorized |
| **连接池大小** | 较小 (max=20) | 较大 (max=50) |

## ⚙️ 自定义配置

### 开发环境覆盖配置
创建 `application-dev-local.yml`（不提交到Git）：
```yaml
spring:
  cloud:
    nacos:
      discovery:
        server-addr: localhost:8848
  data:
    redis:
      host: localhost
      password: your-local-password
```

启动时指定：
```bash
java -jar api-gateway.jar --spring.profiles.active=dev,local
```

### 生产环境变量
生产环境建议使用环境变量或外部配置中心：

```bash
# Redis配置
export REDIS_HOST=192.168.1.10
export REDIS_PORT=6379
export REDIS_PASSWORD=your-strong-password
export REDIS_DATABASE=0

# Nacos配置
export NACOS_SERVER_ADDR=prod-nacos-cluster:8848
export NACOS_NAMESPACE=prod

# Spring Profile
export SPRING_PROFILES_ACTIVE=prod

java -jar api-gateway.jar
```

## 🔍 验证配置

### 1. 检查当前激活的Profile
```bash
curl http://localhost:8081/actuator/env | grep "activeProfiles"
```

### 2. 检查Redis连接
```bash
curl http://localhost:8081/actuator/health
```

### 3. 检查Nacos注册
访问 Nacos 控制台，查看服务是否注册成功

### 4. 测试限流功能
```bash
# 快速发送多个请求测试限流
for i in {1..15}; do 
  curl -s -o /dev/null -w "%{http_code}\n" http://localhost:8081/api/auth/login
done
```

预期结果：前10个返回200，后面的返回429

## 📝 注意事项

1. **不要将敏感信息写入配置文件**
   - Redis密码、数据库密码等使用环境变量
   - 生产环境配置中的密码都是占位符

2. **Git忽略本地配置**
   ```gitignore
   # .gitignore
   application-*-local.yml
   ```

3. **配置优先级**
   ```
   命令行参数 > 环境变量 > profile配置文件 > 主配置文件
   ```

4. **限流配置位置**
   - 所有限流器Bean定义在 `RateLimiterConfig.java`
   - 路由引用在各自的profile配置文件中

5. **生产环境部署前检查清单**
   - [ ] Redis集群/哨兵已部署
   - [ ] Nacos生产环境已配置
   - [ ] 限流参数经过压测调优
   - [ ] CORS配置限制了域名
   - [ ] 日志文件路径有写权限
   - [ ] 监控告警已配置
   - [ ] 健康检查已配置

## 🐛 常见问题

### Q1: 如何确认当前使用的是哪个环境的配置？
查看启动日志，会显示：
```
The following profiles are active: dev
```

### Q2: 开发环境想连接生产Redis测试怎么办？
```bash
export REDIS_HOST=prod-redis-server
export REDIS_PASSWORD=prod-password
java -jar api-gateway.jar --spring.profiles.active=dev
```

### Q3: 为什么限流不生效？
1. 检查Redis是否正常运行
2. 检查日志中是否有Redis连接错误
3. 确认路由配置中是否正确引用了限流器

### Q4: 如何临时禁用限流进行测试？
注释掉路由配置中的 `RequestRateLimiter` filter，或者将限流阈值调大。
