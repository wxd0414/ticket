# 数据库配置说明

## 1. 数据源配置

### MySQL连接配置
```yaml
spring:
  datasource:
    driver-class-name: com.mysql.cj.jdbc.Driver
    url: jdbc:mysql://localhost:3306/ticket_order
    username: root
    password: root
```

**需要修改的配置:**
- `url`: 数据库地址(修改host和port)
- `username`: 数据库用户名
- `password`: 数据库密码

### Druid连接池配置

| 配置项 | 默认值 | 说明 |
|--------|--------|------|
| initial-size | 5 | 初始连接数 |
| min-idle | 10 | 最小空闲连接数 |
| max-active | 20 | 最大活跃连接数 |
| max-wait | 60000 | 获取连接最大等待时间(ms) |
| time-between-eviction-runs-millis | 60000 | 检测间隔时间(ms) |
| min-evictable-idle-time-millis | 300000 | 最小生存时间(ms) |
| max-evictable-idle-time-millis | 900000 | 最大生存时间(ms) |

## 2. 数据库自动初始化

### 配置说明
```yaml
spring:
  sql:
    init:
      mode: always  # 启动时自动执行SQL脚本
      schema-locations: classpath:db/schema.sql
      continue-on-error: false  # 出错时停止
      encoding: utf-8
```

### 初始化模式
- **always**: 总是执行(开发环境推荐)
- **embedded**: 仅嵌入式数据库执行
- **never**: 从不执行(生产环境推荐)

### 注意事项
⚠️ **重要**: 
- `schema.sql` 使用了 `CREATE TABLE IF NOT EXISTS`,可以安全重复执行
- 测试数据使用了固定ID,重复执行会报主键冲突
- 生产环境建议设置 `mode: never`,手动管理数据库变更

## 3. Druid监控

### 访问地址
```
http://localhost:8080/druid
```

### 登录信息
- 用户名: `admin`
- 密码: `admin`

### 监控功能
- ✅ SQL监控 - 查看所有执行的SQL
- ✅ URI监控 - 请求统计
- ✅ Spring监控 - Bean调用统计
- ✅ 数据源监控 - 连接池状态
- ✅ Web应用监控 - 会话信息

### 慢SQL记录
配置了慢SQL阈值为5秒:
```yaml
connection-properties: druid.stat.slowSqlMillis=5000
```

## 4. MyBatis Plus配置

已在 `application.yml` 中配置:
```yaml
mybatis-plus:
  mapper-locations: classpath*:/mapper/**/*.xml
  type-aliases-package: com.example.ticket.order.entity
  global-config:
    db-config:
      id-type: ASSIGN_ID  # 雪花算法
      logic-delete-field: deleted
  configuration:
    map-underscore-to-camel-case: true  # 驼峰转换
    log-impl: org.apache.ibatis.logging.stdout.StdOutImpl  # SQL日志
```

## 5. 使用步骤

### 第一步: 安装MySQL
确保已安装MySQL 8.0+并启动服务

### 第二步: 创建数据库
```sql
CREATE DATABASE IF NOT EXISTS ticket_order 
DEFAULT CHARACTER SET utf8mb4 
COLLATE utf8mb4_unicode_ci;
```

### 第三步: 修改配置
编辑 `application.yml`,修改数据库连接信息:
```yaml
spring:
  datasource:
    url: jdbc:mysql://你的IP:3306/ticket_order
    username: 你的用户名
    password: 你的密码
```

### 第四步: 启动应用
```bash
mvn spring-boot:run
```

应用启动时会自动:
1. 连接数据库
2. 执行 `schema.sql` 创建表结构
3. 插入测试数据

### 第五步: 验证
访问 Druid 监控: http://localhost:8080/druid

## 6. 常见问题

### Q1: 连接失败
**错误**: `Communications link failure`
**解决**: 
- 检查MySQL是否启动
- 检查URL、用户名、密码是否正确
- 检查防火墙设置

### Q2: 时区错误
**错误**: `The server time zone value is unrecognized`
**解决**: URL中已添加 `serverTimezone=Asia/Shanghai`

### Q3: 公钥检索错误
**错误**: `Public Key Retrieval is not allowed`
**解决**: URL中已添加 `allowPublicKeyRetrieval=true`

### Q4: 重复执行SQL报错
**错误**: `Duplicate entry for key 'PRIMARY'`
**解决**: 
- 删除测试数据的INSERT语句
- 或设置 `continue-on-error: true`(不推荐)
- 或删除数据库重新初始化

## 7. 生产环境建议

### 安全配置
```yaml
spring:
  sql:
    init:
      mode: never  # 禁止自动初始化
  
  datasource:
    druid:
      stat-view-servlet:
        enabled: false  # 关闭监控页面
      filters: stat,wall  # 移除slf4j,使用专业日志
```

### 性能优化
```yaml
spring:
  datasource:
    druid:
      initial-size: 10
      min-idle: 20
      max-active: 50
      max-wait: 30000
```

### 连接池监控
建议集成Prometheus + Grafana监控连接池状态
