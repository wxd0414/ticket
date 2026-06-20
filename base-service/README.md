# Base Service 用户登录服务配置说明

## 📋 服务概述

base-service 是机票系统的用户认证中心,提供用户注册、登录、Token生成等功能。

---

## 🚀 快速启动

### 1. 创建数据库

```sql
CREATE DATABASE IF NOT EXISTS ticket_base DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
```

### 2. 修改配置文件

编辑 `src/main/resources/application.yml`:

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/ticket_base?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true
    username: root      # 修改为你的MySQL用户名
    password: root      # 修改为你的MySQL密码
```

### 3. 启动服务

```bash
cd D:\project\ticket\base-service
mvn spring-boot:run
```

**注意**: 保持窗口打开,不要关闭!

---

## 🔗 API接口

### 1️⃣ 用户注册

**请求**:
```
POST http://localhost:8082/api/auth/register
Content-Type: application/json

{
  "username": "zhangsan",
  "password": "123456",
  "nickname": "张三"
}
```

**响应**:
```json
{
  "success": true,
  "message": "注册成功",
  "data": {
    "id": 123456789,
    "username": "zhangsan",
    "nickname": "张三",
    "createTime": "2026-06-19T23:00:00"
  }
}
```

---

### 2️⃣ 用户登录

**请求**:
```
POST http://localhost:8082/api/auth/login
Content-Type: application/json

{
  "username": "admin",
  "password": "123456"
}
```

**响应**:
```json
{
  "success": true,
  "message": "登录成功",
  "data": {
    "token": "eyJhbGciOiJIUzI1NiJ9...",
    "userId": 1,
    "username": "admin",
    "nickname": "管理员"
  }
}
```

---

### 3️⃣ 获取用户信息

**请求**:
```
GET http://localhost:8082/api/auth/user/{id}
Authorization: Bearer {token}
```

**响应**:
```json
{
  "success": true,
  "data": {
    "id": 1,
    "username": "admin",
    "nickname": "管理员",
    "phone": "13800138000",
    "email": "admin@example.com"
  }
}
```

---

## 📊 数据库表结构

### t_user (用户表)

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT | 主键ID(雪花算法) |
| username | VARCHAR(50) | 用户名(唯一) |
| password | VARCHAR(255) | 密码(BCrypt加密) |
| nickname | VARCHAR(50) | 昵称 |
| phone | VARCHAR(20) | 手机号 |
| email | VARCHAR(100) | 邮箱 |
| create_time | DATETIME | 创建时间 |
| update_time | DATETIME | 更新时间 |
| deleted | TINYINT | 逻辑删除(0-未删除,1-已删除) |

---

## 🔐 安全特性

### 1. 密码加密
- 使用 **BCrypt** 强哈希算法
- 密码永远不会以明文存储
- 每次加密生成的hash都不同

### 2. JWT Token
- 有效期: **24小时**
- 签名算法: **HS256**
- 包含用户ID和用户名

### 3. 逻辑删除
- 数据不会真正从数据库删除
- 通过 `deleted` 字段标记

---

## 🧪 测试账号

系统启动时会自动创建两个测试账号:

| 用户名 | 密码 | 昵称 |
|--------|------|------|
| admin | 123456 | 管理员 |
| test | 123456 | 测试用户 |

---

## 📝 SQL日志

服务启动后,在控制台可以看到执行的SQL语句:

```
DEBUG c.e.b.mapper.UserMapper.selectOne - ==>  Preparing: SELECT id,username,password,nickname,phone,email,create_time,update_time,deleted FROM t_user WHERE deleted=0 AND (username = ?)
DEBUG c.e.b.mapper.UserMapper.selectOne - ==> Parameters: admin(String)
DEBUG c.e.b.mapper.UserMapper.selectOne - <==      Total: 1
```

---

## 🔧 Druid监控

访问Druid监控面板:
- URL: http://localhost:8082/druid
- 用户名: admin
- 密码: admin

可以查看:
- SQL执行统计
- 连接池状态
- 慢SQL记录

---

## ⚠️ 常见问题

### 1. 端口冲突
如果8082端口被占用,修改 `application.yml`:
```yaml
server:
  port: 8083  # 改成其他端口
```

### 2. 数据库连接失败
检查:
- MySQL是否启动
- 数据库 `ticket_base` 是否创建
- 用户名密码是否正确

### 3. JWT密钥不安全
生产环境应该从环境变量读取:
```java
private static final String SECRET_KEY = System.getenv("JWT_SECRET_KEY");
```

---

## 🎯 下一步

1. **集成到网关**: 在api-gateway添加base-service路由
2. **Token验证**: 在其他服务中添加JWT验证拦截器
3. **权限控制**: 基于角色的访问控制(RBAC)
4. **单点登录**: 实现SSO功能

---

## 📦 技术栈

- Spring Boot 3.2.5
- MyBatis Plus 3.5.5
- Spring Security (密码加密)
- JWT (jjwt 0.11.5)
- MySQL 8.0+
- Druid 1.2.20
- Lombok
