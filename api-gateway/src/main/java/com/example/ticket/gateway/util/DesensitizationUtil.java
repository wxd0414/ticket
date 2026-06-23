package com.example.ticket.gateway.util;

/**
 * 数据脱敏工具类
 * 用于对用户敏感信息进行脱敏处理
 */
public class DesensitizationUtil {

    /**
     * 对姓名进行脱敏
     * 规则: 
     * - 2个字: 张* -> 张*
     * - 3个字: 张三丰 -> 张*丰
     * - 4个字及以上: 欧阳娜娜 -> 欧**娜
     * 
     * @param fullName 完整姓名
     * @return 脱敏后的姓名
     */
    public static String desensitizeName(String fullName) {
        if (fullName == null || fullName.isEmpty()) {
            return "";
        }
        
        int length = fullName.length();
        if (length == 1) {
            return "*";
        } else if (length == 2) {
            return fullName.charAt(0) + "*";
        } else if (length == 3) {
            return fullName.charAt(0) + "*" + fullName.charAt(length - 1);
        } else {
            // 4个字及以上: 保留首尾,中间用*替代
            StringBuilder sb = new StringBuilder();
            sb.append(fullName.charAt(0));
            for (int i = 1; i < length - 1; i++) {
                sb.append("*");
            }
            sb.append(fullName.charAt(length - 1));
            return sb.toString();
        }
    }

    /**
     * 对手机号进行脱敏
     * 规则: 138****5678 (保留前3后4)
     * 
     * @param phone 手机号
     * @return 脱敏后的手机号
     */
    public static String desensitizePhone(String phone) {
        if (phone == null || phone.isEmpty()) {
            return "";
        }
        
        if (phone.length() != 11) {
            return phone;
        }
        
        return phone.substring(0, 3) + "****" + phone.substring(7);
    }

    /**
     * 对邮箱进行脱敏
     * 规则: z***@example.com (@前面保留第一个字符)
     * 
     * @param email 邮箱地址
     * @return 脱敏后的邮箱
     */
    public static String desensitizeEmail(String email) {
        if (email == null || email.isEmpty()) {
            return "";
        }
        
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
     * 对身份证号进行脱敏
     * 规则: 110101********1234 (保留前6后4)
     * 
     * @param idNo 身份证号
     * @return 脱敏后的身份证号
     */
    public static String desensitizeIdNo(String idNo) {
        if (idNo == null || idNo.isEmpty()) {
            return "";
        }
        
        if (idNo.length() < 10) {
            return idNo;
        }
        
        int length = idNo.length();
        return idNo.substring(0, 6) + "********" + idNo.substring(length - 4);
    }

    /**
     * 对用户名进行脱敏(适用于英文用户名)
     * 规则: admin -> a***n (保留首尾)
     * 
     * @param username 用户名
     * @return 脱敏后的用户名
     */
    public static String desensitizeUsername(String username) {
        if (username == null || username.isEmpty()) {
            return "";
        }
        
        int length = username.length();
        if (length == 1) {
            return "*";
        } else if (length == 2) {
            return username.charAt(0) + "*";
        } else {
            // 保留首尾,中间用*替代
            StringBuilder sb = new StringBuilder();
            sb.append(username.charAt(0));
            for (int i = 1; i < length - 1; i++) {
                sb.append("*");
            }
            sb.append(username.charAt(length - 1));
            return sb.toString();
        }
    }

    /**
     * 对Authorization头进行脱敏
     * 规则: Bearer eyJhbG...xyz -> Bearer eyJh******xyz
     * 
     * @param authHeader Authorization头
     * @return 脱敏后的Authorization头
     */
    public static String desensitizeAuthHeader(String authHeader) {
        if (authHeader == null || authHeader.isEmpty()) {
            return "";
        }
        
        if (!authHeader.startsWith("Bearer ")) {
            return "***";
        }
        
        String token = authHeader.substring(7);
        if (token.length() <= 10) {
            return "Bearer ***";
        }
        
        // 保留前4和后4个字符
        return "Bearer " + token.substring(0, 4) + "******" + token.substring(token.length() - 4);
    }
}
