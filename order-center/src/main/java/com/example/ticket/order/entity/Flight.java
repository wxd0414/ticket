package com.example.ticket.order.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 航班信息实体类
 */
@Data
@TableName("t_flight")
public class Flight implements Serializable {
    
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
     * 航班号
     */
    private String flightNo;

    /**
     * 航空公司代码
     */
    private String airlineCode;

    /**
     * 航空公司名称
     */
    private String airlineName;

    /**
     * 出发机场
     */
    private String departureAirport;

    /**
     * 出发城市
     */
    private String departureCity;

    /**
     * 到达机场
     */
    private String arrivalAirport;

    /**
     * 到达城市
     */
    private String arrivalCity;

    /**
     * 起飞时间
     */
    private LocalDateTime departureTime;

    /**
     * 到达时间
     */
    private LocalDateTime arrivalTime;

    /**
     * 飞行时长(分钟)
     */
    private Integer duration;

    /**
     * 机型
     */
    private String aircraftType;

    /**
     * 航班状态: 1-正常, 2-延误, 3-取消, 4-备降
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
}

