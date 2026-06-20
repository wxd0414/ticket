package com.example.ticket.order.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 机票信息实体类
 */
@Data
@TableName("t_ticket")
public class Ticket implements Serializable {
    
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
     * 乘客ID
     */
    private Long passengerId;

    /**
     * 航班ID
     */
    private Long flightId;

    // ==================== 票务信息 ====================
    /**
     * 票号(电子客票号)
     */
    private String ticketNo;

    /**
     * PNR(预订记录编号)
     */
    private String pnr;

    /**
     * 舱位等级: ECONOMY-经济舱, BUSINESS-商务舱, FIRST-头等舱
     */
    private String cabinClass;

    /**
     * 座位号
     */
    private String seatNo;

    // ==================== 价格信息 ====================
    /**
     * 单价
     */
    private BigDecimal unitPrice;

    /**
     * 燃油附加费
     */
    private BigDecimal fuelSurcharge;

    /**
     * 机场建设费
     */
    private BigDecimal airportTax;

    /**
     * 服务费
     */
    private BigDecimal serviceFee;

    /**
     * 票总价
     */
    private BigDecimal totalPrice;

    // ==================== 退改签信息 ====================
    /**
     * 退票政策
     */
    private String refundPolicy;

    /**
     * 改签政策
     */
    private String changePolicy;

    // ==================== 票据状态 ====================
    /**
     * 票据状态: 0-待出票, 1-已出票, 2-已退票, 3-已改签, 4-已使用, 5-已过期
     */
    private Integer ticketStatus;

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
     * 出票时间
     */
    private LocalDateTime issueTime;

    /**
     * 退票时间
     */
    private LocalDateTime refundTime;

    /**
     * 改签时间
     */
    private LocalDateTime changeTime;
}

