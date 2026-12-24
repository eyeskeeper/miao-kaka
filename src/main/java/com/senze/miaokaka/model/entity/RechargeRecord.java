package com.senze.miaokaka.model.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

import static com.baomidou.mybatisplus.annotation.IdType.ASSIGN_ID;

/**
 * 充值记录 实体类
 *
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("recharge_record")
public class RechargeRecord implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * id
     */
    @TableId(type = ASSIGN_ID)
    private Long id;

    /**
     * 用户id
     */
    private Long userId;

    /**
     * 充值金额（分）
     */
    private long amount;

    /**
     * 支付方式：stripe/alipay/wechat
     */
    private String paymentMethod;

    /**
     * 第三方支付ID
     */
    private String paymentId;

    /**
     * 状态：pending/success/failed/refunded
     */
    private String status;

    /**
     * 充值说明
     */
    private String description;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;

}
