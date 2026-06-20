package com.example.ticket.order.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 乘客信息实体类
 */
@Data
@TableName("t_passenger")
public class Passenger implements Serializable {
    
    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 订单ID
     */
    private Long orderId;

    /**
     * 乘客姓名
     */
    private String passengerName;

    /**
     * 证件类型: 1-身份证, 2-护照, 3-军官证
     */
    private Integer passengerIdType;

    /**
     * 证件号码
     */
    private String passengerIdNo;

    /**
     * 联系电话
     */
    private String passengerPhone;

    /**
     * 电子邮箱
     */
    private String passengerEmail;

    /**
     * 是否默认联系人: 0-否, 1-是
     */
    private Integer isDefault;

    /**
     * 逻辑删除: 0-未删除, 1-已删除
     */
    @TableLogic
    private Integer deleted;

    /**
     * 创建时间
     */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}

