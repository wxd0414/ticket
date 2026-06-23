package com.example.baseservice.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.example.baseservice.annotation.Desensitize;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 用户实体
 */
@Data
@TableName("t_user")
public class User implements Serializable {
    
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    @TableField(value = "username")
    @Desensitize(type = Desensitize.DesensitizeType.USERNAME)
    private String username;

    @TableField(value = "password")
    @Desensitize(type = Desensitize.DesensitizeType.PASSWORD)
    private String password;

    @TableField(value = "nickname")
    @Desensitize(type = Desensitize.DesensitizeType.NAME)
    private String nickname;

    @TableField(value = "phone")
    @Desensitize(type = Desensitize.DesensitizeType.PHONE)
    private String phone;

    @TableField(value = "email")
    @Desensitize(type = Desensitize.DesensitizeType.EMAIL)
    private String email;

    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableLogic
    @TableField(value = "deleted")
    private Integer deleted;
}
