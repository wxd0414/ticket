# JWT认证配置说明

## 📋 架构设计

采用**网关JWT验证 + 后端服务信任网关**的混合认证方案:

```
浏览器(携带Token) 
  ↓ 
API网关(验证JWT,提取用户信息) 
  ↓ (添加X-User-Id请求头)
后端服务(信任网关,直接使用用户ID)
```

---

## 🔐 认证流程

### 1. 用户登录

```bash
POST http://localhost:8081/api/auth/login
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

### 2. 访问受保护接口

在请求头中携带Token:

```bash
GET http://localhost:8081/api/orders
Authorization: Bearer eyJhbGciOiJIUzI1NiJ9...
```

**网关处理**:
1. ✅ 验证Token有效性
2. ✅ 解析出用户ID和用户名
3. ✅ 添加请求头 `X-User-Id: 1`
4. ✅ 转发到order-center

**后端服务**:
- 从 `X-User-Id` 请求头获取当前用户ID
- 自动查询该用户的订单列表

---

## 🎯 白名单路径

以下路径**不需要Token**,可以直接访问:

| 路径 | 说明 |
|------|------|
| `/api/auth/login` | 登录接口 |
| `/api/auth/register` | 注册接口 |
| `/actuator/health` | 健康检查 |
| `/druid/*` | Druid监控 |

---

## 🛠️ 技术实现

### API网关(JwtAuthGlobalFilter)

**位置**: `api-gateway/src/main/java/com/example/ticket/gateway/filter/JwtAuthGlobalFilter.java`

**功能**:
1. 拦截所有请求
2. 检查是否在白名单中
3. 验证JWT Token
4. 提取用户信息并添加到请求头
5. 验证失败返回401

**关键代码**:
```java
// 验证Token
Claims claims = validateToken(token);
Long userId = claims.get("userId", Long.class);
String username = claims.getSubject();

// 添加请求头
ServerHttpRequest modifiedRequest = request.mutate()
        .header("X-User-Id", String.valueOf(userId))
        .header("X-Username", username)
        .build();
```

---

### Order-Center(Controller)

**位置**: `order-center/src/main/java/com/example/ticket/order/controller/OrderController.java`

**修改点**:
1. **创建订单**: 从 `X-User-Id` 请求头获取用户ID
2. **查询订单**: 如果未指定userId,自动使用当前用户ID

**示例**:
```java
@PostMapping
public ResponseEntity<Map<String, Object>> createOrder(
        @RequestBody CreateOrderRequest request,
        @RequestHeader(value = "X-User-Id", required = false) Long userIdFromHeader) {
    
    // 优先使用网关传递的用户ID
    Long userId = userIdFromHeader != null ? userIdFromHeader : request.getUserId();
    
    // 业务逻辑...
}
```

---

## 🧪 测试示例

### 测试1: 登录获取Token

```bash
curl -X POST http://localhost:8081/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"123456"}'
```

---

### 测试2: 创建订单(需要Token)

```bash
curl -X POST http://localhost:8081/api/orders \
  -H "Authorization: Bearer YOUR_TOKEN_HERE" \
  -H "Content-Type: application/json" \
  -d '{
    "productName": "北京-上海",
    "quantity": 1,
    "price": 1280.00
  }'
```

**注意**: 不需要传 `userId`,网关会自动添加!

---

### 测试3: 查询当前用户订单

```bash
curl http://localhost:8081/api/orders \
  -H "Authorization: Bearer YOUR_TOKEN_HERE"
```

**结果**: 自动返回当前登录用户的订单列表

---

### 测试4: 未提供Token(应该返回401)

```bash
curl http://localhost:8081/api/orders
```

**响应**:
```json
{
  "success": false,
  "message": "未提供认证Token",
  "code": 401
}
```

---

### 测试5: Token无效(应该返回401)

```bash
curl http://localhost:8081/api/orders \
  -H "Authorization: Bearer invalid_token"
```

**响应**:
```json
{
  "success": false,
  "message": "无效的Token或Token已过期",
  "code": 401
}
```

---

## ⚙️ 配置说明

### JWT密钥配置

**重要**: 网关和base-service必须使用相同的JWT密钥!

**网关**: `api-gateway/src/main/java/com/example/ticket/gateway/filter/JwtAuthGlobalFilter.java`
```java
private static final String SECRET_KEY = "your-secret-key-for-jwt-token-generation-and-validation";
```

**Base Service**: `base-service/src/main/java/com/example/baseservice/util/JwtUtil.java`
```java
private static final String SECRET_KEY = "your-secret-key-for-jwt-token-generation-and-validation";
```

**生产环境建议**:
```java
private static final String SECRET_KEY = System.getenv("JWT_SECRET_KEY");
```

---

## 🔒 安全特性

### 1. Token有效期
- 默认: **24小时**
- 可在 `JwtUtil.java` 中修改

### 2. 签名算法
- 使用 **HS256** (HMAC with SHA-256)
- 防止Token被篡改

### 3. 白名单机制
- 登录/注册接口不需要Token
- 其他所有接口都必须认证

### 4. 请求头传递
- 后端服务信任网关传递的 `X-User-Id`
- 不再重复验证Token,提高性能

---

## 📊 日志示例

### 网关日志

```
🔐 JWT认证过滤器 - 路径: /api/orders
✅ Token验证成功 - 用户ID: 1, 用户名: admin
```

### Order-Center日志

```
✅ 请求来自API网关! Source: API-GATEWAY, Gateway参数: true
📝 创建订单 - 用户ID: 1, 产品: 北京-上海
🔍 自动查询当前用户订单 - 用户ID: 1
```

---

## ⚠️ 常见问题

### Q1: 如何刷新Token?

**A**: 目前不支持自动刷新,需要重新登录。可以后续添加 `/api/auth/refresh` 接口。

---

### Q2: 如何在前端保存Token?

**A**: 推荐使用 `localStorage`:
```javascript
// 登录后保存
localStorage.setItem('token', response.data.token);

// 请求时携带
axios.defaults.headers.common['Authorization'] = `Bearer ${token}`;
```

---

### Q3: WebSocket如何认证?

**A**: 可以通过URL参数传递Token:
```
ws://localhost:8081/ws?token=YOUR_TOKEN
```

网关支持从参数中提取Token。

---

### Q4: 如何排除某个接口不验证?

**A**: 在 `JwtAuthGlobalFilter.WHITE_LIST` 中添加路径:
```java
private static final List<String> WHITE_LIST = Arrays.asList(
    "/api/auth/login",
    "/api/auth/register",
    "/api/public/**"  // 添加这一行
);
```

---

## 🎯 下一步优化

1. **添加Token刷新接口**
2. **实现基于角色的权限控制(RBAC)**
3. **添加限流功能**
4. **记录登录日志**
5. **实现单点登录(SSO)**

---

## 📦 相关文件

| 文件 | 说明 |
|------|------|
| `api-gateway/.../JwtAuthGlobalFilter.java` | JWT验证过滤器 |
| `base-service/.../JwtUtil.java` | JWT工具类 |
| `base-service/.../AuthController.java` | 认证控制器 |
| `order-center/.../OrderController.java` | 订单控制器(已适配) |
