package com.senze.miaokaka.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.senze.miaokaka.common.ErrorCode;
import com.senze.miaokaka.exception.BusinessException;
import com.senze.miaokaka.exception.ThrowUtils;
import com.senze.miaokaka.mapper.UserMapper;
import com.senze.miaokaka.model.entity.BillingRecord;
import com.senze.miaokaka.model.entity.User;
import com.senze.miaokaka.service.BalanceService;
import com.senze.miaokaka.service.BillingRecordService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * 现金余额服务实现：操作 balanceCents（分），每笔写 BillingRecord 供重放对账
 */
@Slf4j
@Service
public class BalanceServiceImpl extends ServiceImpl<UserMapper, User> implements BalanceService {

    @Resource
    BillingRecordService billingRecordService;

    @Override
    public boolean checkBalance(Long userId, long amountCents) {
        if (userId == null || amountCents <= 0) {
            return false;
        }
        User user = getById(userId);
        if (user == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "用户不存在");
        }
        return user.getBalanceCents() >= amountCents;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deductBalance(Long userId, long amountCents, Long requestLogId, String description) {
        if (userId == null || amountCents <= 0) {
            return false;
        }
        User user = getById(userId);

        ThrowUtils.throwIf(user == null, ErrorCode.NOT_FOUND_ERROR, "用户不存在");
        long currentBalance = user.getBalanceCents();

        // 查询余额充足否
        ThrowUtils.throwIf(currentBalance < amountCents, ErrorCode.FORBIDDEN_ERROR,
                "现金余额不足，当前余额：" + currentBalance + " 分，需要：" + amountCents + " 分");

        long newBalance = currentBalance - amountCents;
        user.setBalanceCents(newBalance);
        boolean updated = updateById(user);

        if (!updated) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "扣减余额失败");
        }
        // 记录账单
        BillingRecord billingRecord = BillingRecord.builder()
                .userId(userId)
                .requestLogId(requestLogId)
                .amount(amountCents)
                .balanceBefore(currentBalance)
                .balanceAfter(newBalance)
                .description(description != null ? description : "API调用消费")
                .billingType("api_call")
                .createTime(LocalDateTime.now())
                .build();
        billingRecordService.save(billingRecord);
        log.info("用户 {} 扣减现金余额成功：{} 分 -> {} 分", userId, currentBalance, newBalance);
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean addBalance(Long userId, long amountCents, String description) {
        if (userId == null || amountCents <= 0) {
            return false;
        }
        User user = getById(userId);

        ThrowUtils.throwIf(user == null, ErrorCode.NOT_FOUND_ERROR, "用户不存在");
        long currentBalance = user.getBalanceCents();

        long newBalance = currentBalance + amountCents;

        user.setBalanceCents(newBalance);
        boolean updated = updateById(user);

        if (!updated) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "充值失败");
        }

        // 记录账单
        BillingRecord billingRecord = BillingRecord.builder()
                .userId(userId)
                .requestLogId(null)
                .amount(amountCents)
                .balanceBefore(currentBalance)
                .balanceAfter(newBalance)
                .description(description != null ? description : "账户充值")
                .billingType("recharge")
                .createTime(LocalDateTime.now())
                .build();

        billingRecordService.save(billingRecord);

        log.info("用户 {} 充值成功：{} 分 -> {} 分", userId, currentBalance, newBalance);
        return true;
    }

    @Override
    public long getUserBalance(Long userId) {
        if (userId == null) {
            return 0;
        }
        User user = getById(userId);
        if (user == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "用户不存在");
        }
        return user.getBalanceCents();
    }

    @Override
    public boolean updateBalance(User user) {
        ThrowUtils.throwIf(user == null || user.getId() == null, ErrorCode.PARAMS_ERROR);
        return updateById(user);
    }
}
