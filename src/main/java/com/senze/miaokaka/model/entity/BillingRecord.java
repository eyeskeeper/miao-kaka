package com.senze.miaokaka.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 消费账单 实体类
 *
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("billing_record")
public class BillingRecord implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * id
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 用户id
     */

    private Long userId;

    /**
     * 关联的请求日志ID
     */
    private Long requestLogId;

    /**
     * 关联业务id（死斗id）
     */
    private Long bizId;

    /**
     * 消费金额（分）
     */
    private long amount;

    /**
     * 消费前余额（分）
     */
    private long balanceBefore;

    /**
     * 消费后余额（分）
     */
    private long balanceAfter;

    /**
     * 消费说明
     */
    private String description;

    /**
     * 账单类型：recharge/exchange/deposit/refund/daily_refund/clawback/daily_share/misjudge_clawback/pool_share/api_call
     */
    private String billingType;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

}
