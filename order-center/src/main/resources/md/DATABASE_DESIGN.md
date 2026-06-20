# 机票订单系统 - 四表设计文档

## 数据库概览

本系统采用四表设计,以订单为核心,乘客、航班、机票都通过订单ID关联:
- **t_order**: 订单表(核心表)
- **t_passenger**: 乘客信息表(通过order_id关联订单)
- **t_flight**: 航班信息表(通过order_id关联订单)
- **t_ticket**: 机票信息表(通过order_id关联订单)

## 表关系图

```
                    ┌──────────────┐
                    │   t_order    │ (订单表 - 核心)
                    ├──────────────┤
                    │ id (PK)      │
                    │ order_no     │
                    │ user_id      │
                    │ total_amount │
                    │ seat_count   │
                    │ status       │
                    └──────┬───────┘
                           │
          ┌────────────────┼────────────────┐
          │                │                │
          ▼                ▼                ▼
┌────────────────┐ ┌──────────────┐ ┌──────────────┐
│ t_passenger    │ │  t_flight    │ │  t_ticket    │
├────────────────┤ ├──────────────┤ ├──────────────┤
│ id (PK)        │ │ id (PK)      │ │ id (PK)      │
│ order_id (FK)  │ │ order_id(FK) │ │ order_id(FK) │
│ passenger_name │ │ flight_no    │ │ passenger_id │
│ id_type        │ │ airline      │ │ flight_id    │
│ id_no          │ │ departure    │ │ ticket_no    │
│ phone          │ │ arrival      │ │ cabin_class  │
└────────────────┘ └──────────────┘ │ price        │
                                    └──────────────┘
```

## 详细表结构

### 1. t_order (订单表) - 核心表

订单是整个系统的核心,一个订单可以包含多个乘客、多个航班(中转)、多张机票。

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT | 主键ID (雪花算法) |
| order_no | VARCHAR(64) | 订单号 (唯一) |
| user_id | BIGINT | 用户ID |
| total_amount | DECIMAL(10,2) | 订单总金额 |
| seat_count | INT | 座位总数 |
| status | TINYINT | 订单状态 (见下方说明) |
| deleted | TINYINT | 逻辑删除 (0-未删除, 1-已删除) |
| create_time | DATETIME | 创建时间 |
| update_time | DATETIME | 更新时间 |
| pay_time | DATETIME | 支付时间 |
| ticket_time | DATETIME | 出票时间 |
| cancel_time | DATETIME | 取消时间 |
| refund_time | DATETIME | 退票时间 |

**订单状态:**
- 0: 待支付
- 1: 已支付
- 2: 出票中
- 3: 已出票
- 4: 已取消
- 5: 已退票
- 6: 已完成

**索引:**
- PRIMARY KEY: `id`
- UNIQUE KEY: `uk_order_no` (order_no)
- INDEX: `idx_user_id` (user_id)
- INDEX: `idx_status` (status)
- INDEX: `idx_create_time` (create_time)

---

### 2. t_passenger (乘客信息表)

存储订单中的乘客信息,一个订单可以有多个乘客(多人订票)。

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT | 主键ID |
| order_id | BIGINT | 订单ID (关联t_order) |
| passenger_name | VARCHAR(100) | 乘客姓名 |
| passenger_id_type | TINYINT | 证件类型 (1-身份证, 2-护照, 3-军官证) |
| passenger_id_no | VARCHAR(50) | 证件号码 |
| passenger_phone | VARCHAR(20) | 联系电话 |
| passenger_email | VARCHAR(100) | 电子邮箱 |
| deleted | TINYINT | 逻辑删除 |
| create_time | DATETIME | 创建时间 |
| update_time | DATETIME | 更新时间 |

**索引:**
- PRIMARY KEY: `id`
- INDEX: `idx_order_id` (order_id)
- INDEX: `idx_passenger_id_no` (passenger_id_no)

---

### 3. t_flight (航班信息表)

存储订单中的航班信息,支持中转航班(一个订单多个航班)。

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT | 主键ID |
| order_id | BIGINT | 订单ID (关联t_order) |
| flight_no | VARCHAR(20) | 航班号 |
| airline_code | VARCHAR(10) | 航空公司代码 |
| airline_name | VARCHAR(100) | 航空公司名称 |
| departure_airport | VARCHAR(100) | 出发机场 |
| departure_city | VARCHAR(50) | 出发城市 |
| arrival_airport | VARCHAR(100) | 到达机场 |
| arrival_city | VARCHAR(50) | 到达城市 |
| departure_time | DATETIME | 起飞时间 |
| arrival_time | DATETIME | 到达时间 |
| duration | INT | 飞行时长(分钟) |
| aircraft_type | VARCHAR(50) | 机型 |
| status | TINYINT | 航班状态 (1-正常, 2-延误, 3-取消, 4-备降) |
| deleted | TINYINT | 逻辑删除 |
| create_time | DATETIME | 创建时间 |
| update_time | DATETIME | 更新时间 |

**索引:**
- PRIMARY KEY: `id`
- INDEX: `idx_order_id` (order_id)
- INDEX: `idx_flight_no` (flight_no)
- INDEX: `idx_departure_time` (departure_time)

---

### 4. t_ticket (机票信息表) ⭐新增

存储每张机票的详细信息,是订单、乘客、航班的关联结果。

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT | 主键ID |
| order_id | BIGINT | 订单ID (关联t_order) |
| passenger_id | BIGINT | 乘客ID (关联t_passenger) |
| flight_id | BIGINT | 航班ID (关联t_flight) |
| ticket_no | VARCHAR(64) | 票号(电子客票号) |
| pnr | VARCHAR(20) | PNR(预订记录编号) |
| cabin_class | VARCHAR(20) | 舱位等级 |
| seat_no | VARCHAR(20) | 座位号 |
| unit_price | DECIMAL(10,2) | 单价 |
| fuel_surcharge | DECIMAL(10,2) | 燃油附加费 |
| airport_tax | DECIMAL(10,2) | 机场建设费 |
| service_fee | DECIMAL(10,2) | 服务费 |
| total_price | DECIMAL(10,2) | 票总价 |
| refund_policy | VARCHAR(500) | 退票政策 |
| change_policy | VARCHAR(500) | 改签政策 |
| ticket_status | TINYINT | 票据状态 (见下方说明) |
| deleted | TINYINT | 逻辑删除 |
| create_time | DATETIME | 创建时间 |
| update_time | DATETIME | 更新时间 |
| issue_time | DATETIME | 出票时间 |
| refund_time | DATETIME | 退票时间 |
| change_time | DATETIME | 改签时间 |

**票据状态:**
- 0: 待出票
- 1: 已出票
- 2: 已退票
- 3: 已改签
- 4: 已使用
- 5: 已过期

**索引:**
- PRIMARY KEY: `id`
- UNIQUE KEY: `uk_ticket_no` (ticket_no)
- INDEX: `idx_order_id` (order_id)
- INDEX: `idx_passenger_id` (passenger_id)
- INDEX: `idx_flight_id` (flight_id)
- INDEX: `idx_ticket_status` (ticket_status)

---

## 设计优势

### 1. 以订单为核心
- 所有数据围绕订单组织
- 便于订单维度的查询和统计
- 符合业务流程(先有订单,再有乘客、航班、机票)

### 2. 灵活性高
- 支持一人多票(同一订单多个乘客)
- 支持一票多人(团队票)
- 支持中转航班(一单多航班)
- 支持部分退改签

### 3. 数据完整性
- 通过订单ID保证数据一致性
- 便于事务管理
- 易于实现级联操作

### 4. 扩展性好
- 可轻松添加订单备注表
- 可添加支付记录表
- 可添加操作日志表

## 典型查询场景

### 1. 查询订单详情(含乘客、航班、机票)
```sql
SELECT 
    o.order_no,
    o.total_amount,
    o.status,
    p.passenger_name,
    p.passenger_id_no,
    f.flight_no,
    f.departure_city,
    f.arrival_city,
    f.departure_time,
    t.ticket_no,
    t.cabin_class,
    t.seat_no,
    t.total_price
FROM t_order o
JOIN t_passenger p ON o.id = p.order_id
JOIN t_flight f ON o.id = f.order_id
JOIN t_ticket t ON o.id = t.order_id AND t.passenger_id = p.id AND t.flight_id = f.id
WHERE o.order_no = 'ORD20260619000001';
```

### 2. 查询用户的所有订单
```sql
SELECT 
    o.order_no,
    o.total_amount,
    o.status,
    COUNT(DISTINCT p.id) as passenger_count,
    COUNT(DISTINCT t.id) as ticket_count
FROM t_order o
LEFT JOIN t_passenger p ON o.id = p.order_id
LEFT JOIN t_ticket t ON o.id = t.order_id
WHERE o.user_id = 1001 AND o.deleted = 0
GROUP BY o.id;
```

### 3. 查询某航班的所有乘客
```sql
SELECT DISTINCT
    p.passenger_name,
    p.passenger_id_no,
    p.passenger_phone,
    t.ticket_no,
    t.seat_no
FROM t_flight f
JOIN t_ticket t ON f.id = t.flight_id
JOIN t_passenger p ON t.passenger_id = p.id
WHERE f.flight_no = 'CA1234' 
  AND f.departure_time = '2026-06-20 08:00:00';
```

### 4. 统计订单收入
```sql
SELECT 
    DATE(o.create_time) as order_date,
    COUNT(o.id) as order_count,
    SUM(o.total_amount) as total_revenue,
    SUM(CASE WHEN o.status = 3 THEN 1 ELSE 0 END) as ticketed_count
FROM t_order o
WHERE o.create_time >= '2026-06-01'
  AND o.deleted = 0
GROUP BY DATE(o.create_time)
ORDER BY order_date;
```

## 测试数据说明

SQL脚本提供了完整的测试数据:
- **3个订单**: 不同状态(已出票、已支付、待支付)
- **4个乘客**: 分布在不同订单中
- **3个航班**: 对应3个订单
- **4张机票**: 订单2有2张票(多人订票)

执行 `src/main/resources/db/schema.sql` 即可初始化完整测试数据。
