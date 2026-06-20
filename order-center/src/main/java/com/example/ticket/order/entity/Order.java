package com.example.ticket.order.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单实体类
 */
@Data
@TableName("t_order")
public class Order implements Serializable {
    
    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 订单号
     */
    private String orderNo;

    /**
     * 用户ID
     */
    private Long userId;

    // ==================== 订单金额 ====================
    /**
     * 订单总金额
     */
    private BigDecimal totalAmount;

    /**
     * 座位总数
     */
    private Integer seatCount;

    // ==================== 订单状态 ====================
    /**
     * 订单状态: 0-待支付, 1-已支付, 2-出票中, 3-已出票, 4-已取消, 5-已退票, 6-已完成
     */
    private Integer status;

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

    /**
     * 支付时间
     */
    private LocalDateTime payTime;

    /**
     * 出票时间
     */
    private LocalDateTime ticketTime;

    /**
     * 取消时间
     */
    private LocalDateTime cancelTime;

    /**
     * 退票时间
     */
    private LocalDateTime refundTime;
}
