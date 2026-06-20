# 票务系统 - 多模块项目结构

## 项目概述
这是一个基于Spring Boot的多模块Maven项目,用于票务系统开发。

## 项目结构

```
ticket (父工程)
├── pom.xml                    # 父POM,管理子模块
└── order-center/              # 订单中心模块
    ├── pom.xml                # 订单中心模块POM
    └── src/
        ├── main/
        │   ├── java/
        │   │   └── com/example/ticket/order/
        │   │       ├── OrderCenterApplication.java    # 启动类
        │   │       ├── controller/                     # 控制器层
        │   │       │   └── OrderController.java
        │   │       ├── service/                        # 服务层
        │   │       │   └── OrderService.java
        │   │       ├── repository/                     # 数据访问层
        │   │       │   └── OrderRepository.java
        │   │       └── entity/                         # 实体层
        │   │           └── Order.java
        │   └── resources/
        │       └── application.properties              # 配置文件
        └── test/
            └── java/
                └── com/example/ticket/order/
                    └── OrderCenterApplicationTests.java
```

## 模块说明

### 1. ticket (父工程)
- **类型**: POM项目
- **作用**: 统一管理依赖版本和子模块
- **打包方式**: pom

### 2. order-center (订单中心)
- **类型**: Spring Boot应用
- **端口**: 8080
- **功能**: 
  - 订单创建、查询、更新、删除
  - 订单状态管理(待支付、已支付、已取消、已完成)
  - 提供RESTful API接口

## 如何运行

### 编译整个项目
```bash
mvn clean install
```

### 运行订单中心模块
```bash
cd order-center
mvn spring-boot:run
```

或者在IDE中直接运行 `OrderCenterApplication.java`

## API接口文档

订单中心模块提供以下API接口:

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | /api/orders | 创建订单 |
| GET | /api/orders | 查询所有订单 |
| GET | /api/orders/{id} | 根据ID查询订单 |
| GET | /api/orders/no/{orderNo} | 根据订单号查询 |
| GET | /api/orders/user/{userId} | 根据用户ID查询 |
| GET | /api/orders/status/{status} | 根据状态查询 |
| PUT | /api/orders/{id}/pay | 支付订单 |
| PUT | /api/orders/{id}/cancel | 取消订单 |
| PUT | /api/orders/{id}/complete | 完成订单 |
| DELETE | /api/orders/{id} | 删除订单 |

### 示例: 创建订单

```bash
curl -X POST http://localhost:8080/api/orders \
  -H "Content-Type: application/json" \
  -d '{
    "userId": 1,
    "productName": "产品A",
    "quantity": 2,
    "price": 99.99
  }'
```

## 技术栈

- Java 17
- Spring Boot 3.2.5
- Maven
- Spring Web

## 扩展建议

1. **添加新模块**: 在父pom.xml的`<modules>`中添加新模块
2. **数据库集成**: 添加MyBatis或JPA依赖,配置数据源
3. **缓存**: 集成Redis提升性能
4. **消息队列**: 使用RabbitMQ或Kafka处理异步任务
5. **安全**: 集成Spring Security进行权限控制
