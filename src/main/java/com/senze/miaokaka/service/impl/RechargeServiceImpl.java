package com.senze.miaokaka.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.senze.miaokaka.common.ErrorCode;
import com.senze.miaokaka.exception.BusinessException;
import com.senze.miaokaka.mapper.RechargeRecordMapper;
import com.senze.miaokaka.model.entity.RechargeRecord;
import com.senze.miaokaka.service.BalanceService;
import com.senze.miaokaka.service.RechargeService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@Slf4j
public class RechargeServiceImpl extends ServiceImpl<RechargeRecordMapper, RechargeRecord> implements RechargeService {

    @Resource
    BalanceService balanceService;

    @Override
    public RechargeRecord createRechargeRecord(Long userId, long amountCents, String paymentMethod) {
        RechargeRecord record = RechargeRecord.builder()
                .userId(userId)
                .amount(amountCents)
                .paymentMethod(paymentMethod)
                .status("pending")
                .description("账户充值")
                .createTime(LocalDateTime.now())
                .updateTime(LocalDateTime.now())
                .build();

        save(record);
        log.info("创建充值记录：用户 {}, 金额 {} 分", userId, amountCents);
        return record;
    }

    @Override
    public boolean updateRechargeStatus(Long recordId, String status, String paymentId) {
        RechargeRecord record = getById(recordId);
        if (record == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "充值记录不存在");
        }
        record.setStatus(status);
        record.setPaymentId(paymentId);
        updateById(record);
        record.setUpdateTime(LocalDateTime.now());
        return true;
    }

    @Override
    public RechargeRecord getByPaymentId(String paymentId) {
        QueryWrapper<RechargeRecord> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("payment_id", paymentId);
        return getOne(queryWrapper);
    }

    @Override
    public Page<RechargeRecord> listUserRechargeRecords(Long userId, int pageNum, int pageSize) {
        QueryWrapper<RechargeRecord> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("user_id", userId)
                .orderByDesc("create_time");
        return page(new Page<>(pageNum, pageSize), queryWrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean completeRecharge(Long recordId, String paymentId) {
        RechargeRecord record = getById(recordId);
        if (record == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "充值记录不存在");
        }

        // 防止重复处理
        if ("success".equals(record.getStatus())) {
            log.warn("充值记录 {} 已经处理过，跳过", recordId);
            return true;
        }


        // 更新充值记录状态
        boolean grabbed = update(Wrappers.<RechargeRecord>lambdaUpdate()
                .set(RechargeRecord::getStatus, "success")
                .set(RechargeRecord::getPaymentId, paymentId)
                .set(RechargeRecord::getUpdateTime, LocalDateTime.now())
                .eq(RechargeRecord::getId, recordId)
                .eq(RechargeRecord::getStatus, "pending"));   // ← 原子条件，代替先读后判

        // 3. 没抢到：要么已处理过（幂等），要么状态异常，都不加钱
        if( !grabbed) {
            // 查最新的信息
            RechargeRecord latest = getById(recordId);
            if ("success".equals(latest.getStatus())) {
                log.warn("充值记录 {} 已处理过，幂等跳过", recordId);
                return true;   // 对调用方而言这单就是成功的
            }
            log.error("充值记录 {} 状态异常（{}），拒绝入账", recordId, latest.getStatus());
            return false;

        }else{

            //增加用户余额（分）
            balanceService.addBalance(record.getUserId(), record.getAmount(), "充值：" + paymentId);
            log.info("充值完成：用户 {}, 金额 {} 分, 支付ID {}", record.getUserId(), record.getAmount(), paymentId);
            return true;

        }

    }
}
