package com.example.baseservice.serializer;

import com.example.baseservice.annotation.Desensitize;
import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.BeanProperty;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.ser.ContextualSerializer;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;

/**
 * 脱敏序列化器
 * 当字段标注了 @Desensitize 注解时,在 JSON 序列化时自动脱敏
 */
@Slf4j
public class DesensitizationSerializer extends JsonSerializer<String> implements ContextualSerializer {
    
    private Desensitize.DesensitizeType type;
    
    public DesensitizationSerializer() {
    }
    
    public DesensitizationSerializer(Desensitize.DesensitizeType type) {
        this.type = type;
    }
    
    @Override
    public void serialize(String value, JsonGenerator gen, SerializerProvider provider) throws IOException {
        if (value == null || value.isEmpty()) {
            gen.writeNull();
            return;
        }
        
        log.debug("[脱敏序列化] 原始值: {}, 类型: {}", value, type);
        
        // 根据脱敏类型执行对应的脱敏规则
        String desensitizedValue = desensitize(value, type);
        
        log.debug("[脱敏序列化] 脱敏后: {}", desensitizedValue);
        
        gen.writeString(desensitizedValue);
    }
    
    /**
     * 获取上下文序列化器
     * Jackson 在序列化时会调用此方法,获取字段的注解信息
     */
    @Override
    public JsonSerializer<?> createContextual(SerializerProvider prov, BeanProperty property) {
        // 获取字段上的 @Desensitize 注解
        Desensitize desensitize = property.getAnnotation(Desensitize.class);
        if (desensitize != null) {
            return new DesensitizationSerializer(desensitize.type());
        }
        return this;
    }
    
    /**
     * 根据脱敏类型执行脱敏
     */
    private String desensitize(String value, Desensitize.DesensitizeType type) {
        if (value == null || value.isEmpty()) {
            return "";
        }
        
        return switch (type) {
            case USERNAME -> desensitizeUsername(value);
            case NAME -> desensitizeName(value);
            case PHONE -> desensitizePhone(value);
            case EMAIL -> desensitizeEmail(value);
            case ID_CARD -> desensitizeIdCard(value);
            case PASSWORD -> "***";
            case ADDRESS -> desensitizeAddress(value);
            case BANK_CARD -> desensitizeBankCard(value);
            default -> value;
        };
    }
    
    /**
     * 用户名脱敏 - 保留首尾字符
     */
    private String desensitizeUsername(String username) {
        int length = username.length();
        if (length <= 2) {
            return username.charAt(0) + "*";
        }
        return username.charAt(0) + "***" + username.charAt(length - 1);
    }
    
    /**
     * 姓名脱敏 - 根据长度智能脱敏
     */
    private String desensitizeName(String name) {
        int length = name.length();
        if (length == 1) {
            return "*";
        } else if (length == 2) {
            return name.charAt(0) + "*";
        } else if (length == 3) {
            return name.charAt(0) + "*" + name.charAt(length - 1);
        } else {
            StringBuilder sb = new StringBuilder();
            sb.append(name.charAt(0));
            for (int i = 1; i < length - 1; i++) {
                sb.append("*");
            }
            sb.append(name.charAt(length - 1));
            return sb.toString();
        }
    }
    
    /**
     * 手机号脱敏 - 保留前3后4
     */
    private String desensitizePhone(String phone) {
        if (phone.length() != 11) {
            return phone;
        }
        return phone.substring(0, 3) + "****" + phone.substring(7);
    }
    
    /**
     * 邮箱脱敏 - @前保留第一个字符
     */
    private String desensitizeEmail(String email) {
        int atIndex = email.indexOf("@");
        if (atIndex <= 1) {
            return email;
        }
        String localPart = email.substring(0, atIndex);
        String domainPart = email.substring(atIndex);
        
        StringBuilder sb = new StringBuilder();
        sb.append(localPart.charAt(0));
        for (int i = 1; i < localPart.length(); i++) {
            sb.append("*");
        }
        sb.append(domainPart);
        return sb.toString();
    }
    
    /**
     * 身份证号脱敏 - 保留前6后4
     */
    private String desensitizeIdCard(String idCard) {
        if (idCard.length() < 10) {
            return idCard;
        }
        int length = idCard.length();
        return idCard.substring(0, 6) + "********" + idCard.substring(length - 4);
    }
    
    /**
     * 地址脱敏 - 保留前6后4
     */
    private String desensitizeAddress(String address) {
        if (address.length() <= 10) {
            return address;
        }
        return address.substring(0, 6) + "****" + address.substring(address.length() - 4);
    }
    
    /**
     * 银行卡号脱敏 - 保留前4后4
     */
    private String desensitizeBankCard(String bankCard) {
        if (bankCard.length() < 8) {
            return bankCard;
        }
        int length = bankCard.length();
        return bankCard.substring(0, 4) + "***********" + bankCard.substring(length - 4);
    }
}
