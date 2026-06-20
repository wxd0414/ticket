-- 创建数据库(如果不存在)
-- 注意: 由于JDBC URL中已配置 createDatabaseIfNotExist=true,此步骤可省略
-- CREATE DATABASE IF NOT EXISTS `ticket_order` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- ==================== 1. 订单表 ====================
CREATE TABLE IF NOT EXISTS `t_order` (
    `id` BIGINT NOT NULL COMMENT '主键ID',
    `order_no` VARCHAR(64) NOT NULL COMMENT '订单号',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    
    -- 订单金额
    `total_amount` DECIMAL(10, 2) NOT NULL COMMENT '订单总金额',
    `seat_count` INT NOT NULL DEFAULT 1 COMMENT '座位总数',
    
    -- 订单状态
    `status` TINYINT NOT NULL DEFAULT 0 COMMENT '订单状态: 0-待支付, 1-已支付, 2-出票中, 3-已出票, 4-已取消, 5-已退票, 6-已完成',
    `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除: 0-未删除, 1-已删除',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `pay_time` DATETIME DEFAULT NULL COMMENT '支付时间',
    `ticket_time` DATETIME DEFAULT NULL COMMENT '出票时间',
    `cancel_time` DATETIME DEFAULT NULL COMMENT '取消时间',
    `refund_time` DATETIME DEFAULT NULL COMMENT '退票时间',
    
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_order_no` (`order_no`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_status` (`status`),
    KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='订单表';

-- ==================== 2. 乘客信息表 ====================
CREATE TABLE IF NOT EXISTS `t_passenger` (
    `id` BIGINT NOT NULL COMMENT '主键ID',
    `order_id` BIGINT NOT NULL COMMENT '订单ID',
    `passenger_name` VARCHAR(100) NOT NULL COMMENT '乘客姓名',
    `passenger_id_type` TINYINT NOT NULL DEFAULT 1 COMMENT '证件类型: 1-身份证, 2-护照, 3-军官证',
    `passenger_id_no` VARCHAR(50) NOT NULL COMMENT '证件号码',
    `passenger_phone` VARCHAR(20) NOT NULL COMMENT '联系电话',
    `passenger_email` VARCHAR(100) DEFAULT NULL COMMENT '电子邮箱',
    `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除: 0-未删除, 1-已删除',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    
    PRIMARY KEY (`id`),
    KEY `idx_order_id` (`order_id`),
    KEY `idx_passenger_id_no` (`passenger_id_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='乘客信息表';

-- ==================== 3. 航班信息表 ====================
CREATE TABLE IF NOT EXISTS `t_flight` (
    `id` BIGINT NOT NULL COMMENT '主键ID',
    `order_id` BIGINT NOT NULL COMMENT '订单ID',
    `flight_no` VARCHAR(20) NOT NULL COMMENT '航班号',
    `airline_code` VARCHAR(10) NOT NULL COMMENT '航空公司代码',
    `airline_name` VARCHAR(100) NOT NULL COMMENT '航空公司名称',
    `departure_airport` VARCHAR(100) NOT NULL COMMENT '出发机场',
    `departure_city` VARCHAR(50) NOT NULL COMMENT '出发城市',
    `arrival_airport` VARCHAR(100) NOT NULL COMMENT '到达机场',
    `arrival_city` VARCHAR(50) NOT NULL COMMENT '到达城市',
    `departure_time` DATETIME NOT NULL COMMENT '起飞时间',
    `arrival_time` DATETIME NOT NULL COMMENT '到达时间',
    `duration` INT DEFAULT NULL COMMENT '飞行时长(分钟)',
    `aircraft_type` VARCHAR(50) DEFAULT NULL COMMENT '机型',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '航班状态: 1-正常, 2-延误, 3-取消, 4-备降',
    `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除: 0-未删除, 1-已删除',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    
    PRIMARY KEY (`id`),
    KEY `idx_order_id` (`order_id`),
    KEY `idx_flight_no` (`flight_no`),
    KEY `idx_departure_time` (`departure_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='航班信息表';

-- ==================== 4. 机票信息表 ====================
CREATE TABLE IF NOT EXISTS `t_ticket` (
    `id` BIGINT NOT NULL COMMENT '主键ID',
    `order_id` BIGINT NOT NULL COMMENT '订单ID',
    `passenger_id` BIGINT NOT NULL COMMENT '乘客ID',
    `flight_id` BIGINT NOT NULL COMMENT '航班ID',
    
    -- 票务信息
    `ticket_no` VARCHAR(64) DEFAULT NULL COMMENT '票号(电子客票号)',
    `pnr` VARCHAR(20) DEFAULT NULL COMMENT 'PNR(预订记录编号)',
    `cabin_class` VARCHAR(20) NOT NULL COMMENT '舱位等级: ECONOMY-经济舱, BUSINESS-商务舱, FIRST-头等舱',
    `seat_no` VARCHAR(20) DEFAULT NULL COMMENT '座位号',
    
    -- 价格信息
    `unit_price` DECIMAL(10, 2) NOT NULL COMMENT '单价',
    `fuel_surcharge` DECIMAL(10, 2) DEFAULT 0.00 COMMENT '燃油附加费',
    `airport_tax` DECIMAL(10, 2) DEFAULT 0.00 COMMENT '机场建设费',
    `service_fee` DECIMAL(10, 2) DEFAULT 0.00 COMMENT '服务费',
    `total_price` DECIMAL(10, 2) NOT NULL COMMENT '票总价',
    
    -- 退改签信息
    `refund_policy` VARCHAR(500) DEFAULT NULL COMMENT '退票政策',
    `change_policy` VARCHAR(500) DEFAULT NULL COMMENT '改签政策',
    
    -- 票据状态
    `ticket_status` TINYINT NOT NULL DEFAULT 0 COMMENT '票据状态: 0-待出票, 1-已出票, 2-已退票, 3-已改签, 4-已使用, 5-已过期',
    `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除: 0-未删除, 1-已删除',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `issue_time` DATETIME DEFAULT NULL COMMENT '出票时间',
    `refund_time` DATETIME DEFAULT NULL COMMENT '退票时间',
    `change_time` DATETIME DEFAULT NULL COMMENT '改签时间',
    
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_ticket_no` (`ticket_no`),
    KEY `idx_order_id` (`order_id`),
    KEY `idx_passenger_id` (`passenger_id`),
    KEY `idx_flight_id` (`flight_id`),
    KEY `idx_ticket_status` (`ticket_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='机票信息表';

-- ==================== 插入测试数据(可选) ====================
-- 如需插入测试数据,请取消以下注释
-- 注意: 重复执行会导致主键冲突,建议先清空数据库

/*
-- 1. 插入订单数据
INSERT INTO `t_order` (`id`, `order_no`, `user_id`, `total_amount`, `seat_count`, `status`, `pay_time`, `ticket_time`) 
SELECT 1, 'ORD20260619000001', 1001, 1280.00, 1, 3, '2026-06-19 10:00:00', '2026-06-19 10:05:00'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_order WHERE id = 1);

INSERT INTO `t_order` (`id`, `order_no`, `user_id`, `total_amount`, `seat_count`, `status`, `pay_time`, `ticket_time`) 
SELECT 2, 'ORD20260619000002', 1002, 5160.00, 2, 1, '2026-06-19 11:00:00', NULL
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_order WHERE id = 2);

INSERT INTO `t_order` (`id`, `order_no`, `user_id`, `total_amount`, `seat_count`, `status`, `pay_time`, `ticket_time`) 
SELECT 3, 'ORD20260619000003', 1001, 3680.00, 1, 0, NULL, NULL
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_order WHERE id = 3);

-- 2. 插入乘客数据
INSERT INTO `t_passenger` (`id`, `order_id`, `passenger_name`, `passenger_id_type`, `passenger_id_no`, `passenger_phone`, `passenger_email`) VALUES
(1, 1, '张三', 1, '110101199001011234', '13800138000', 'zhangsan@example.com'),
(2, 2, '李四', 1, '110101199003033456', '13800138002', 'lisi@example.com'),
(3, 2, '李五', 1, '110101199004044567', '13800138003', 'liwu@example.com'),
(4, 3, '王五', 2, 'E12345678', '13800138004', 'wangwu@example.com');

-- 3. 插入航班数据
INSERT INTO `t_flight` 
(`id`, `order_id`, `flight_no`, `airline_code`, `airline_name`, `departure_airport`, `departure_city`, `arrival_airport`, `arrival_city`, 
 `departure_time`, `arrival_time`, `duration`, `aircraft_type`, `status`) 
VALUES
(1, 1, 'CA1234', 'CA', '中国国际航空', '北京首都国际机场', '北京', '上海虹桥国际机场', '上海', 
 '2026-06-20 08:00:00', '2026-06-20 10:30:00', 150, 'Boeing 737-800', 1),

(2, 2, 'MU5678', 'MU', '东方航空', '上海虹桥国际机场', '上海', '广州白云国际机场', '广州', 
 '2026-06-21 14:00:00', '2026-06-21 16:30:00', 150, 'Airbus A320', 1),

(3, 3, 'CZ3456', 'CZ', '南方航空', '广州白云国际机场', '广州', '成都双流国际机场', '成都', 
 '2026-06-22 09:30:00', '2026-06-22 12:00:00', 150, 'Boeing 787-9', 1);

-- 4. 插入机票数据
INSERT INTO `t_ticket` 
(`id`, `order_id`, `passenger_id`, `flight_id`, `ticket_no`, `pnr`, `cabin_class`, `seat_no`, 
 `unit_price`, `fuel_surcharge`, `airport_tax`, `service_fee`, `total_price`, `ticket_status`, `issue_time`) 
VALUES
(1, 1, 1, 1, '9991234567890', 'ABCDEF', 'ECONOMY', '12A', 
 1180.00, 50.00, 50.00, 0.00, 1280.00, 1, '2026-06-19 10:05:00'),

(2, 2, 2, 2, '9991234567891', 'GHIJKL', 'BUSINESS', '3C', 
 2480.00, 50.00, 50.00, 0.00, 2580.00, 0, NULL),

(3, 2, 3, 2, '9991234567892', 'GHIJKL', 'BUSINESS', '3D', 
 2480.00, 50.00, 50.00, 0.00, 2580.00, 0, NULL),

(4, 3, 4, 3, NULL, NULL, 'FIRST', NULL, 
 3580.00, 50.00, 50.00, 0.00, 3680.00, 0, NULL);
*/

