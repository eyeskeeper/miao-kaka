package com.senze.miaokaka.service.impl;

import com.senze.miaokaka.common.ErrorCode;
import com.senze.miaokaka.config.StripeConfig;
import com.senze.miaokaka.exception.BusinessException;
import com.senze.miaokaka.model.entity.RechargeRecord;
import com.senze.miaokaka.service.RechargeService;
import com.senze.miaokaka.service.StripePaymentService;
import com.stripe.exception.SignatureVerificationException;
import com.stripe.exception.StripeException;
import com.stripe.model.Event;
import com.stripe.model.checkout.Session;
import com.stripe.net.Webhook;
import com.stripe.param.checkout.SessionCreateParams;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class StripePaymentServiceImpl implements StripePaymentService {

    @Resource
    StripeConfig stripeConfig;

    @Resource
    RechargeService rechargeService;


    @Override
    public Session createCheckoutSession(Long userId, long amountCents, String successUrl, String cancelUrl) {
        try{

            // 创建充值记录
            RechargeRecord record = rechargeService.createRechargeRecord(userId, amountCents, "stripe");

            // 创建 Stripe Checkout Session（unit_amount 本就是最小货币单位：分）
            SessionCreateParams params = SessionCreateParams.builder()
                    .setMode(SessionCreateParams.Mode.PAYMENT)
                    .setSuccessUrl(successUrl + "?session_id={CHECKOUT_SESSION_ID}")
                    .setCancelUrl(cancelUrl)
                    .addLineItem(
                            SessionCreateParams.LineItem.builder()
                                    .setPriceData(
                                            SessionCreateParams.LineItem.PriceData.builder()
                                                    // 人民币
                                                    .setCurrency("cny")
                                                    // 金额（分）
                                                    .setUnitAmount(amountCents)
                                                    .setProductData(
                                                            SessionCreateParams.LineItem.PriceData.ProductData.builder()
                                                                    .setName("喵卡卡账户充值")
                                                                    .setDescription("充值金额：¥" + amountCents / 100 + "." + String.format("%02d", amountCents % 100))
                                                                    .build()
                                                    )
                                                    .build()
                                    )
                                    .setQuantity(1L)
                                    .build()
                    )
                    .putMetadata("userId", userId.toString())
                    .putMetadata("recordId", record.getId().toString())
                    .putMetadata("amountCents", Long.toString(amountCents))
                    .build();

            Session session = Session.create(params);
            log.info("创建 Stripe 支付会话成功：用户 {}, 金额 {} 分, SessionID {}", userId, amountCents, session.getId());
            return session;

        } catch (StripeException e) {
            log.error("创建 Stripe 支付会话失败：{}", e.getMessage(), e);
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "创建支付会话失败：" + e.getMessage());
        }
    }

    @Override
    public boolean handlePaymentSuccess(String sessionId) {
        try{
            Session session = Session.retrieve(sessionId);
            if (!"paid".equals(session.getPaymentStatus())) {
                log.warn("支付会话 {} 状态不是已支付：{}", sessionId, session.getPaymentStatus());
                return false;
            }



            String recordIdStr = session.getMetadata().get("recordId");
            if (recordIdStr == null) {
                log.error("支付会话 {} 缺少 recordId 元数据", sessionId);
                return false;
            }

            Long recordId = Long.parseLong(recordIdStr);

            // 完成充值
            rechargeService.completeRecharge(recordId, sessionId);

            log.info("处理支付成功回调完成：SessionID {}", sessionId);
            return true;

        } catch (StripeException e) {

            log.error("获取支付会话失败：{}", e.getMessage(), e);
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "获取支付会话失败");
        }
    }

    @Override
    public Event constructWebhookEvent(String payload, String sigHeader) {
        try {
            return Webhook.constructEvent(payload, sigHeader, stripeConfig.getWebhookSecret());
        } catch (SignatureVerificationException e) {
            log.error("Webhook 签名验证失败：{}", e.getMessage());
            throw new BusinessException(ErrorCode.FORBIDDEN_ERROR, "Webhook 签名验证失败");
        }
    }
}
