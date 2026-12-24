package com.senze.miaokaka.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.senze.miaokaka.model.entity.User;

/**
 * 现金余额服务（balanceCents，分）：充值入账与按量消费扣减，BillingRecord 记账
 */
public interface BalanceService extends IService<User> {

    boolean checkBalance(Long userId, long amountCents);

    boolean deductBalance(Long userId, long amountCents, Long requestLogId, String description);

    boolean addBalance(Long userId, long amountCents, String description);

    long getUserBalance(Long userId);

    boolean updateBalance(User user);
}
