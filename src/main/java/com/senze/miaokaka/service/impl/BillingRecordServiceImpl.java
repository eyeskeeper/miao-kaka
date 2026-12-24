package com.senze.miaokaka.service.impl;


import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.senze.miaokaka.mapper.BillingRecordMapper;
import com.senze.miaokaka.model.entity.BillingRecord;
import com.senze.miaokaka.service.BillingRecordService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 消费账单服务实现
 */
@Service
@Slf4j
public class BillingRecordServiceImpl extends ServiceImpl<BillingRecordMapper, BillingRecord> implements BillingRecordService {

    @Override
    public Page<BillingRecord> listUserBillingRecords(Long userId, int pageNum, int pageSize) {
        QueryWrapper<BillingRecord> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("userId", userId);
        queryWrapper.orderByDesc("create_time");

        return page(new Page<>(pageNum, pageSize), queryWrapper);
    }

    @Override
    public long getUserTotalSpending(Long userId) {

        return baseMapper.sumAmount(userId, "api_call");
    }

    @Override
    public long getUserTotalRecharge(Long userId) {
        return baseMapper.sumAmount(userId, "recharge");
    }
}
