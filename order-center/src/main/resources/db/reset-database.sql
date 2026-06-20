-- 删除数据库(谨慎使用!)
DROP DATABASE IF EXISTS `ticket_order`;

-- 重新创建数据库
CREATE DATABASE IF NOT EXISTS `ticket_order` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE `ticket_order`;

-- 显示所有表(验证)
SHOW TABLES;
