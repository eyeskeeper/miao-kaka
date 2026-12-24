package com.senze.miaokaka.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.senze.miaokaka.model.entity.CoinTransaction;
import com.senze.miaokaka.model.vo.WalletVO;

/**
 * 钱包服务：死斗现金（balance_cents，分）+ 喵币（miao_coins，商城货币）
 * 现金只随 billing_record 流水变动（balance_after 可重放对账）；
 * 喵币流水记 coin_transaction；两币 1:1，单向（现金 → 喵币，不可回兑）
 *
 * @author <a href="https://github.com/eyeskeeper">冉森</a>
 */
public interface WalletService extends IService<CoinTransaction> {

    /**
     * 注册赠送喵币（仅注册流程调用）
     */
    void grantRegisterGift(Long userId);

    /**
     * 扣押金（现金余额原子条件更新，不足抛业务异常）
     */
    void chargeDeposit(Long userId, long amount, Long duelId);

    /**
     * 打卡喵币奖励（BOSS 配额打完后的喵币期 / 讨伐完成礼）
     */
    void grantCheckInCoins(Long userId, long amount, String note);

    /**
     * 退还（开始前退出 / 结算自退）
     */
    void refund(Long userId, long amount, Long duelId, String remark);

    /**
     * 奖池分得
     */
    void awardPoolShare(Long userId, long amount, Long duelId);

    /**
     * 死斗每日打卡退还（打卡提交当天即发当日份额 押金/T）
     */
    void dailyRefund(Long userId, long amount, Long duelId);

    /**
     * 凭证驳回追回当日奖励（无条件扣减，允许余额临时为负）
     */
    void clawbackDaily(Long userId, long amount, Long duelId);

    /**
     * 每日缺卡分成发放（次日打卡即领昨日缺卡池均分；正额收益，与押金返还是两条流水）
     */
    void dailyShare(Long userId, long amount, Long duelId, String note);

    /**
     * 误判垫付扣回（改判通过且份额已被每日池分走，从组长钱包扣回；无条件扣减允许为负）
     */
    void misjudgeClawback(Long userId, long amount, Long duelId, String note);

    /**
     * 现金余额 1:1 兑换喵币（单事务：原子扣现金 + 原子加喵币 + 双账本各一条流水），
     * 返回兑换后的喵币余额
     */
    long exchangeCentsToCoins(Long userId, long amountCents);

    /**
     * 当前现金余额（分）
     */
    long getCentsBalance(Long userId);

    /**
     * 当前喵币余额
     */
    long getCoinBalance(Long userId);

    /**
     * 钱包视图：现金余额 + 喵币余额 + 现金流水分页
     */
    WalletVO walletDetail(Long userId, int current, int pageSize);
}
