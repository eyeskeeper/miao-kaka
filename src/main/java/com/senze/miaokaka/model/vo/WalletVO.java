package com.senze.miaokaka.model.vo;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.senze.miaokaka.model.entity.BillingRecord;
import lombok.Data;

import java.io.Serializable;

/**
 * 钱包视图：现金余额（分）+ 喵币余额 + 现金流水分页
 *
 * @author <a href="https://github.com/eyeskeeper">冉森</a>
 */
@Data
public class WalletVO implements Serializable {

    /**
     * 现金余额（分；Stripe 充值入账，死斗押金与奖励结算用）
     */
    private long balance;

    /**
     * 喵币余额（商城货币）
     */
    private long coinBalance;

    /**
     * 现金流水（billing_record：充值/兑换/押金/退还/奖池/追回）
     */
    private Page<BillingRecord> transactions;

    private static final long serialVersionUID = 1L;
}
