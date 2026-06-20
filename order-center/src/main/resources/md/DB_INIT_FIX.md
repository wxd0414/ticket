# 数据库初始化问题解决

## 问题
启动应用时报错: `Duplicate entry '1' for key 't_order.PRIMARY'`

## 原因
测试数据使用了固定ID,重复执行SQL脚本时会导致主键冲突。

## 解决方案(已实施) ✅

### 1. 测试数据已注释
在 [schema.sql](file://D:/project/ticket/order-center/src/main/resources/db/schema.sql) 中,所有INSERT测试数据已被注释掉(`/* ... */`)。

**好处:**
- ✅ 避免主键冲突
- ✅ 可安全重复执行建表语句
- ✅ 需要测试数据时可手动取消注释

### 2. 自动创建数据库
JDBC URL中已配置 `createDatabaseIfNotExist=true`,会自动创建数据库。

## 如何使用

### 方式一:仅创建表结构(推荐)
直接启动应用即可,只会创建4张空表:
```bash
mvn spring-boot:run
```

### 方式二:插入测试数据
如需测试数据,有两种方法:

#### 方法A: 取消注释(一次性)
1. 编辑 `schema.sql`
2. 删除 `/*` 和 `*/`
3. 清空数据库: `DROP DATABASE ticket_order;`
4. 重启应用

#### 方法B: 使用reset脚本
```bash
# 在MySQL中执行
mysql -u root -p123456 < reset-database.sql
mysql -u root -p123456 < src/main/resources/db/schema.sql
```

### 方式三:通过API创建数据(生产推荐)
启动应用后,使用REST API创建订单数据:
```bash
curl -X POST http://localhost:8080/api/orders \
  -H "Content-Type: application/json" \
  -d '{
    "userId": 1001,
    "passengerName": "张三",
    ...
  }'
```

## 当前状态
✅ 数据库会自动创建  
✅ 表结构会自动创建  
✅ 不会插入测试数据(避免冲突)  
✅ 可安全重复启动应用  

## 下一步
启动应用后,可以通过Druid监控查看表结构:
http://localhost:8080/druid
