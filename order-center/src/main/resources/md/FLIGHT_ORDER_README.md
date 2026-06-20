# 机票订单系统说明

## 业务概述
这是一个机票预订订单管理系统,支持航班订单的创建、查询、支付、出票等功能。

## 数据库设计

### 表名: t_flight_order (航班订单表)

#### 字段说明

##### 1. 基础信息
- `id`: 主键ID (雪花算法生成)
- `order_no`: 订单号 (唯一索引)
- `user_id`: 用户ID

##### 2. 乘客信息
- `passenger_name`: 乘客姓名
- `passenger_id_type`: 证件类型 (1-身份证, 2-护照, 3-军官证)
- `passenger_id_no`: 证件号码
- `passenger_phone`: 联系电话

##### 3. 航班信息
- `flight_no`: 航班号 (如: CA1234)
- `airline_code`: 航空公司代码 (如: CA, MU, CZ)
- `airline_name`: 航空公司名称
- `departure_airport`: 出发机场
- `departure_city`: 出发城市
- `arrival_airport`: 到达机场
- `arrival_city`: 到达城市
- `departure_time`: 起飞时间
- `arrival_time`: 到达时间

##### 4. 舱位信息
- `cabin_class`: 舱位等级
  - ECONOMY: 经济舱
  - BUSINESS: 商务舱
  - FIRST: 头等舱
- `seat_count`: 座位数量
- `unit_price`: 单价
- `total_amount`: 总金额

##### 5. 订单状态
- `status`: 订单状态
  - 0: 待支付
  - 1: 已支付
  - 2: 出票中
  - 3: 已出票
  - 4: 已取消
  - 5: 已退票
  - 6: 已完成
- `deleted`: 逻辑删除 (0-未删除, 1-已删除)

##### 6. 时间信息
- `create_time`: 创建时间
- `update_time`: 更新时间
- `pay_time`: 支付时间
- `ticket_time`: 出票时间

## 技术架构

### 核心技术栈
- **ORM框架**: MyBatis Plus 3.5.5
- **数据库**: MySQL 8.0+
- **连接池**: Druid 1.2.20
- **工具库**: Lombok

### 项目结构
```
com.example.ticket.order
├── config/              # 配置类
│   └── MybatisPlusConfig.java
├── entity/              # 实体类
│   └── FlightOrder.java
├── mapper/              # Mapper接口
│   └── FlightOrderMapper.java
├── repository/          # 数据访问层(可选)
├── service/             # 业务逻辑层
└── controller/          # 控制器层
```

## API接口设计

### 订单管理接口

#### 1. 创建订单
```
POST /api/orders
{
  "userId": 1001,
  "passengerName": "张三",
  "passengerIdType": 1,
  "passengerIdNo": "110101199001011234",
  "passengerPhone": "13800138000",
  "flightNo": "CA1234",
  "airlineCode": "CA",
  "airlineName": "中国国际航空",
  "departureAirport": "北京首都国际机场",
  "departureCity": "北京",
  "arrivalAirport": "上海虹桥国际机场",
  "arrivalCity": "上海",
  "departureTime": "2026-06-20 08:00:00",
  "arrivalTime": "2026-06-20 10:30:00",
  "cabinClass": "ECONOMY",
  "seatCount": 1,
  "unitPrice": 1280.00
}
```

#### 2. 查询订单
- GET /api/orders/{id} - 根据ID查询
- GET /api/orders/no/{orderNo} - 根据订单号查询
- GET /api/orders/user/{userId} - 根据用户ID查询
- GET /api/orders/status/{status} - 根据状态查询

#### 3. 订单操作
- PUT /api/orders/{id}/pay - 支付订单
- PUT /api/orders/{id}/cancel - 取消订单
- PUT /api/orders/{id}/ticket - 出票
- PUT /api/orders/{id}/refund - 退票

## 业务流程

### 1. 订票流程
```
用户选择航班 → 填写乘客信息 → 创建订单(待支付) 
→ 支付订单(已支付) → 出票中 → 出票完成(已出票)
```

### 2. 取消流程
```
待支付/已支付 → 申请取消 → 订单取消
```

### 3. 退票流程
```
已出票 → 申请退票 → 订单退票
```

## 索引设计

### 主键索引
- `id`: 主键

### 唯一索引
- `order_no`: 订单号唯一

### 普通索引
- `user_id`: 用户ID (查询用户订单)
- `flight_no`: 航班号 (查询航班订单)
- `status`: 订单状态 (状态筛选)
- `departure_time`: 起飞时间 (时间范围查询)
- `create_time`: 创建时间 (时间统计)

## 扩展建议

### 短期优化
1. 添加参数校验 (@Valid)
2. 统一异常处理
3. 统一响应格式
4. 添加业务日志

### 中期优化
1. 集成Redis缓存热点数据
2. 添加分布式锁防止超售
3. 集成消息队列异步处理
4. 添加订单超时自动取消

### 长期优化
1. 分库分表设计
2. 读写分离
3. 微服务拆分
4. 容灾备份
