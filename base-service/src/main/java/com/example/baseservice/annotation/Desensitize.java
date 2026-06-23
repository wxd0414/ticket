package com.example.baseservice.annotation;

import com.fasterxml.jackson.annotation.JacksonAnnotationsInside;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.example.baseservice.serializer.DesensitizationSerializer;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 数据脱敏注解
 * 使用方式: 在需要脱敏的字段上添加此注解
 * 
 * 示例:
 * @Desensitize(type = DesensitizeType.PHONE)
 * private String phone;
 */
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@JacksonAnnotationsInside
@JsonSerialize(using = DesensitizationSerializer.class)
public @interface Desensitize {
    
    /**
     * 脱敏类型
     */
    DesensitizeType type();
    
    /**
     * 脱敏类型枚举
     */
    enum DesensitizeType {
        /**
         * 用户名脱敏 - 保留首尾字符
         * admin -> a***n
         */
        USERNAME,
        
        /**
         * 姓名脱敏 - 根据长度智能脱敏
         * 张三 -> 张*
         * 张三丰 -> 张*丰
         * 欧阳娜娜 -> 欧**娜
         */
        NAME,
        
        /**
         * 手机号脱敏 - 保留前3后4
         * 13812345678 -> 138****5678
         */
        PHONE,
        
        /**
         * 邮箱脱敏 - @前保留第一个字符
         * admin@example.com -> a****@example.com
         */
        EMAIL,
        
        /**
         * 身份证号脱敏 - 保留前6后4
         * 110101199001011234 -> 110101********1234
         */
        ID_CARD,
        
        /**
         * 密码脱敏 - 全部替换为***
         * 123456 -> ***
         */
        PASSWORD,
        
        /**
         * 地址脱敏 - 保留前6后4
         */
        ADDRESS,
        
        /**
         * 银行卡号脱敏 - 保留前4后4
         * 6222021234567890123 -> 6222***********0123
         */
        BANK_CARD
    }
}
