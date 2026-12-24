package com.senze.miaokaka.mapper;


import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.senze.miaokaka.model.entity.BillingRecord;
import org.apache.ibatis.annotations.Select;
import org.springframework.data.repository.query.Param;

/**
 * 消费账单 Mapper
 *
 * @author <a href="https://codefather.cn">编程导航学习圈</a>
 */
public interface BillingRecordMapper extends BaseMapper<BillingRecord> {
    @Select("SELECT COALESCE(SUM(amount), 0) FROM billing_record " +
            "WHERE user_id = #{userId} AND billing_type = #{billingType}")
    long sumAmount(@Param("userId") Long userId,
                   @Param("billingType") String billingType);


}
