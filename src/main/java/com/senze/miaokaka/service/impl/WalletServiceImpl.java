package com.senze.miaokaka.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.senze.miaokaka.common.ErrorCode;
import com.senze.miaokaka.constant.DuelConstant;
import com.senze.miaokaka.exception.BusinessException;
import com.senze.miaokaka.exception.ThrowUtils;
import com.senze.miaokaka.mapper.CoinTransactionMapper;
import com.senze.miaokaka.mapper.UserMapper;
import com.senze.miaokaka.model.entity.BillingRecord;
import com.senze.miaokaka.model.entity.CoinTransaction;
import com.senze.miaokaka.model.entity.User;
import com.senze.miaokaka.model.vo.WalletVO;
import com.senze.miaokaka.service.BillingRecordService;
import com.senze.miaokaka.service.CacheService;
import com.senze.miaokaka.service.WalletService;
import com.senze.miaokaka.utils.MoneyUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * 钱包服务实现：死斗现金（balance_cents，分）+ 喵币（miao_coins，商城货币）
 * 扣款一律"条件原子更新"，行级并发天然串行；
 * 现金每笔写 billing_record、喵币每笔写 coin_transaction（balance_after 供重放对账）
 *
 * @author <a href="https://github.com/eyeskeeper">冉森</a>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class WalletServiceImpl extends ServiceImpl<CoinTransactionMapper, CoinTransaction>
        implements WalletService {

    private final UserMapper userMapper;

    private final CacheService cacheService;

    private final BillingRecordService billingRecordService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void grantRegisterGift(Long userId) {
        addCoins(userId, DuelConstant.REGISTER_GIFT_COINS);
        recordCoins(userId, DuelConstant.COIN_TX_REGISTER_GIFT, DuelConstant.REGISTER_GIFT_COINS,
                null, "注册赠送喵币");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void chargeDeposit(Long userId, long amount, Long duelId) {
        ThrowUtils.throwIf(amount <= 0, ErrorCode.PARAMS_ERROR, "押金数额不合法");
        // 原子条件更新：现金余额不足时影响行数为 0
        LambdaUpdateWrapper<User> uw = new LambdaUpdateWrapper<>();
        uw.eq(User::getId, userId)
                .ge(User::getBalanceCents, amount)
                .setSql("balance_cents = balance_cents - " + amount);
        int rows = userMapper.update(null, uw);
        if (rows == 0) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR,
                    "现金余额不足（需 " + MoneyUtil.formatYuan(amount) + "）");
        }
        cacheService.evict(CacheService.keyUser(userId));
        recordCents(userId, "deposit", -amount, duelId, "死斗押金托管");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void grantCheckInCoins(Long userId, long amount, String note) {
        if (amount <= 0) {
            return;
        }
        addCoins(userId, amount);
        recordCoins(userId, DuelConstant.COIN_TX_CHECKIN, amount, null, note);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void refund(Long userId, long amount, Long duelId, String remark) {
        if (amount <= 0) {
            return;
        }
        addCents(userId, amount);
        recordCents(userId, "refund", amount, duelId, remark);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void awardPoolShare(Long userId, long amount, Long duelId) {
        if (amount <= 0) {
            return;
        }
        addCents(userId, amount);
        recordCents(userId, "pool_share", amount, duelId, "死斗奖池分得");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void dailyRefund(Long userId, long amount, Long duelId) {
        if (amount <= 0) {
            return;
        }
        addCents(userId, amount);
        recordCents(userId, "daily_refund", amount, duelId, "死斗每日打卡退还");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void clawbackDaily(Long userId, long amount, Long duelId) {
        if (amount <= 0) {
            return;
        }
        // 无条件扣减：追回场景允许余额临时为负，保证账目精确
        deductCentsUnconditionally(userId, amount);
        recordCents(userId, "clawback", -amount, duelId, "凭证驳回，追回当日奖励");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void dailyShare(Long userId, long amount, Long duelId, String note) {
        if (amount <= 0) {
            return;
        }
        addCents(userId, amount);
        recordCents(userId, "daily_share", amount, duelId, note);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void misjudgeClawback(Long userId, long amount, Long duelId, String note) {
        if (amount <= 0) {
            return;
        }
        // 无条件扣减：组长垫付场景允许余额为负（与驳回追回同口径）
        deductCentsUnconditionally(userId, amount);
        recordCents(userId, "misjudge_clawback", -amount, duelId, note);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public long exchangeCentsToCoins(Long userId, long amountCents) {
        ThrowUtils.throwIf(userId == null, ErrorCode.PARAMS_ERROR, "用户不能为空");
        ThrowUtils.throwIf(amountCents <= 0, ErrorCode.PARAMS_ERROR, "兑换数额不合法");
        // 原子条件扣现金：余额不足时影响行数为 0（同事务内失败即回滚）
        LambdaUpdateWrapper<User> uw = new LambdaUpdateWrapper<>();
        uw.eq(User::getId, userId)
                .ge(User::getBalanceCents, amountCents)
                .setSql("balance_cents = balance_cents - " + amountCents);
        int rows = userMapper.update(null, uw);
        if (rows == 0) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR,
                    "现金余额不足（需 " + MoneyUtil.formatYuan(amountCents) + "）");
        }
        addCoins(userId, amountCents);
        cacheService.evict(CacheService.keyUser(userId));
        recordCents(userId, "exchange", -amountCents, null, "兑换喵币");
        recordCoins(userId, DuelConstant.COIN_TX_EXCHANGE, amountCents, null,
                "现金余额兑换喵币（1:1）");
        return getCoinBalance(userId);
    }

    @Override
    public long getCentsBalance(Long userId) {
        User user = userMapper.selectById(userId);
        ThrowUtils.throwIf(user == null, ErrorCode.NOT_FOUND_ERROR, "用户不存在");
        return user.getBalanceCents();
    }

    @Override
    public long getCoinBalance(Long userId) {
        User user = userMapper.selectById(userId);
        ThrowUtils.throwIf(user == null, ErrorCode.NOT_FOUND_ERROR, "用户不存在");
        return user.getMiaoCoins();
    }

    @Override
    public WalletVO walletDetail(Long userId, int current, int pageSize) {
        WalletVO vo = new WalletVO();
        vo.setBalance(getCentsBalance(userId));
        vo.setCoinBalance(getCoinBalance(userId));
        Page<BillingRecord> page = billingRecordService.page(new Page<>(current, pageSize),
                new LambdaQueryWrapper<BillingRecord>()
                        .eq(BillingRecord::getUserId, userId)
                        .orderByDesc(BillingRecord::getId));
        vo.setTransactions(page);
        return vo;
    }

    /**
     * 加喵币（赠送/奖励/兑入为正数路径）；登录态用户对象含余额字段，需随写逐出保证 /me 实时
     */
    private void addCoins(Long userId, long amount) {
        LambdaUpdateWrapper<User> uw = new LambdaUpdateWrapper<>();
        uw.eq(User::getId, userId)
                .setSql("miao_coins = miao_coins + " + amount);
        int rows = userMapper.update(null, uw);
        ThrowUtils.throwIf(rows == 0, ErrorCode.NOT_FOUND_ERROR, "用户不存在");
        cacheService.evict(CacheService.keyUser(userId));
    }

    /**
     * 加现金（退还/奖池/缺卡分成为正数路径）
     */
    private void addCents(Long userId, long amount) {
        LambdaUpdateWrapper<User> uw = new LambdaUpdateWrapper<>();
        uw.eq(User::getId, userId)
                .setSql("balance_cents = balance_cents + " + amount);
        int rows = userMapper.update(null, uw);
        ThrowUtils.throwIf(rows == 0, ErrorCode.NOT_FOUND_ERROR, "用户不存在");
        cacheService.evict(CacheService.keyUser(userId));
    }

    /**
     * 无条件扣现金（追回/垫付扣回：允许余额临时为负，保证账目精确）
     */
    private void deductCentsUnconditionally(Long userId, long amount) {
        LambdaUpdateWrapper<User> uw = new LambdaUpdateWrapper<>();
        uw.eq(User::getId, userId)
                .setSql("balance_cents = balance_cents - " + amount);
        int rows = userMapper.update(null, uw);
        ThrowUtils.throwIf(rows == 0, ErrorCode.NOT_FOUND_ERROR, "用户不存在");
        cacheService.evict(CacheService.keyUser(userId));
    }

    /**
     * 写喵币流水（coin_transaction；balance_after 以变动后的实际余额为准）
     */
    private void recordCoins(Long userId, int type, long amount, Long bizId, String remark) {
        CoinTransaction tx = new CoinTransaction();
        tx.setUserId(userId);
        tx.setType(type);
        tx.setAmount(amount);
        tx.setBizId(bizId);
        tx.setRemark(remark);
        tx.setBalanceAfter(getCoinBalance(userId));
        save(tx);
    }

    /**
     * 写现金流水（billing_record；amount 存正数、方向由 billingType 表达，
     * signedAmount 传入时带符号用于推 balance_before）
     */
    private void recordCents(Long userId, String billingType, long signedAmount, Long bizId, String description) {
        long balanceAfter = getCentsBalance(userId);
        BillingRecord record = BillingRecord.builder()
                .userId(userId)
                .requestLogId(null)
                .bizId(bizId)
                .amount(Math.abs(signedAmount))
                .balanceBefore(balanceAfter - signedAmount)
                .balanceAfter(balanceAfter)
                .description(description)
                .billingType(billingType)
                .createTime(LocalDateTime.now())
                .build();
        billingRecordService.save(record);
    }
}
