# 数据库初始化指南

## 前置条件

✅ 已安装 MySQL 8.0+
✅ 已配置数据库密码: `123456`
✅ SQL脚本位置: `order-center/src/main/resources/db/schema.sql`

---

## 方式一: Spring Boot自动初始化(推荐) ⭐

### 优点
- ✅ 一键启动,自动建表
- ✅ 自动插入测试数据
- ✅ 无需手动操作

### 步骤

#### 1. 确保MySQL已启动
```bash
# Windows服务方式
net start MySQL80

# 或者检查MySQL状态
mysql -u root -p123456 -e "SELECT 1;"
```

#### 2. 创建数据库(可选,可自动创建)
```sql
CREATE DATABASE IF NOT EXISTS ticket_order 
DEFAULT CHARACTER SET utf8mb4 
COLLATE utf8mb4_unicode_ci;
```

#### 3. 启动应用
```bash
cd order-center
mvn spring-boot:run
```

或者在IDE中运行 `OrderCenterApplication.java`

#### 4. 验证初始化
查看控制台日志,应该看到类似输出:
```
Executing schema script: class path resource [db/schema.sql]
Initialized database with schema and data
```

访问 Druid 监控确认: http://localhost:8080/druid
- 用户名: admin
- 密码: admin

---

## 方式二: 手动执行SQL脚本

### 优点
- ✅ 更可控
- ✅ 适合生产环境
- ✅ 可以看到详细执行过程

### 步骤

#### 1. 登录MySQL
```bash
mysql -u root -p123456
```

#### 2. 执行SQL脚本
```sql
-- 方式A: 使用source命令
source D:/project/ticket/order-center/src/main/resources/db/schema.sql;

-- 方式B: 在命令行执行
-- exit退出MySQL后执行:
mysql -u root -p123456 < D:/project/ticket/order-center/src/main/resources/db/schema.sql
```

#### 3. 验证表结构
```sql
USE ticket_order;

-- 查看所有表
SHOW TABLES;

-- 应该看到4张表:
-- t_order
-- t_passenger  
-- t_flight
-- t_ticket

-- 查看表结构
DESC t_order;
DESC t_passenger;
DESC t_flight;
DESC t_ticket;

-- 查看测试数据
SELECT COUNT(*) FROM t_order;      -- 应该返回 3
SELECT COUNT(*) FROM t_passenger;  -- 应该返回 4
SELECT COUNT(*) FROM t_flight;     -- 应该返回 3
SELECT COUNT(*) FROM t_ticket;     -- 应该返回 4
```

---

## 常见问题

### Q1: 数据库连接失败
**错误信息**: `Communications link failure`

**解决方案**:
1. 检查MySQL是否启动
2. 检查端口是否正确(默认3306)
3. 检查防火墙设置
4. 验证用户名密码: `mysql -u root -p123456`

### Q2: 时区错误
**错误信息**: `The server time zone value is unrecognized`

**解决方案**: 
已在URL中配置 `serverTimezone=Asia/Shanghai`,如果还有问题:
```sql
SET GLOBAL time_zone = '+8:00';
```

### Q3: 重复执行报错
**错误信息**: `Duplicate entry for key 'PRIMARY'`

**原因**: 测试数据使用了固定ID

**解决方案**:
```sql
-- 方案1: 删除数据库重新创建
DROP DATABASE ticket_order;
-- 然后重新执行初始化

-- 方案2: 注释掉INSERT语句,只保留CREATE TABLE
-- 编辑 schema.sql,注释掉所有INSERT语句
```

### Q4: 字符集问题
**错误信息**: `Incorrect string value`

**解决方案**:
确保数据库使用utf8mb4:
```sql
ALTER DATABASE ticket_order 
CHARACTER SET utf8mb4 
COLLATE utf8mb4_unicode_ci;
```

### Q5: 权限不足
**错误信息**: `Access denied`

**解决方案**:
```sql
-- 授予所有权限
GRANT ALL PRIVILEGES ON ticket_order.* TO 'root'@'localhost';
FLUSH PRIVILEGES;
```

---

## 初始化后验证

### 1. 查询订单详情
```sql
SELECT 
    o.order_no,
    p.passenger_name,
    f.flight_no,
    f.departure_city,
    f.arrival_city,
    t.ticket_no,
    t.cabin_class
FROM t_order o
JOIN t_passenger p ON o.id = p.order_id
JOIN t_flight f ON o.id = f.order_id
JOIN t_ticket t ON o.id = t.order_id
WHERE o.id = 1;
```

**预期结果**:
```
order_no: ORD20260619000001
passenger_name: 张三
flight_no: CA1234
departure_city: 北京
arrival_city: 上海
ticket_no: 9991234567890
cabin_class: ECONOMY
```

### 2. 查看订单统计
```sql
SELECT 
    status,
    COUNT(*) as count,
    SUM(total_amount) as total
FROM t_order
GROUP BY status;
```

### 3. 访问Druid监控
打开浏览器: http://localhost:8080/druid
- 查看SQL监控
- 查看数据源状态
- 查看Web应用信息

---

## 生产环境建议

### 1. 修改配置
```yaml
spring:
  sql:
    init:
      mode: never  # 禁止自动初始化
  
  datasource:
    druid:
      stat-view-servlet:
        enabled: false  # 关闭监控页面
```

### 2. 使用Flyway/Liquibase
推荐使用专业的数据库版本管理工具:
- Flyway: 简单轻量
- Liquibase: 功能强大

### 3. 备份策略
```bash
# 定期备份数据库
mysqldump -u root -p123456 ticket_order > backup_$(date +%Y%m%d).sql
```

---

## 下一步

数据库初始化完成后,可以:
1. ✅ 启动应用测试API接口
2. ✅ 编写Service层业务逻辑
3. ✅ 编写Controller层REST API
4. ✅ 集成Redis缓存
5. ✅ 添加单元测试

需要我帮你继续完善Service和Controller层吗?
