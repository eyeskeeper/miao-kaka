package com.senze.miaokaka.service;



import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.IService;
import com.senze.miaokaka.model.entity.BillingRecord;

/**
 * 消费账单服务
 *
 * @author <a href="https://codefather.cn">编程导航学习圈</a>
 */
public interface BillingRecordService extends IService<BillingRecord> {

    /**
     * 获取用户的消费账单列表（分页）
     *
     * @param userId 用户ID
     * @param pageNum 页码
     * @param pageSize 每页大小
     * @return 分页结果
     */
    Page<BillingRecord> listUserBillingRecords(Long userId, int pageNum, int pageSize);

    /**
     * 获取用户的总消费金额（分）
     *
     * @param userId 用户ID
     * @return 总消费金额（分）
     */
    long getUserTotalSpending(Long userId);

    /**
     * 获取用户的总充值金额（分）
     *
     * @param userId 用户ID
     * @return 总充值金额（分）
     */
    long getUserTotalRecharge(Long userId);

}
