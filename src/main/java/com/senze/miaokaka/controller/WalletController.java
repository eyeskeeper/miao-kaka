package com.senze.miaokaka.controller;

import com.senze.miaokaka.common.BaseResponse;
import com.senze.miaokaka.common.ResultUtils;
import com.senze.miaokaka.model.dto.wallet.ExchangeCoinsRequest;
import com.senze.miaokaka.model.entity.User;
import com.senze.miaokaka.model.vo.WalletVO;
import com.senze.miaokaka.service.UserService;
import com.senze.miaokaka.service.WalletService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 钱包接口：现金余额（分，Stripe 充值/死斗）+ 喵币（商城货币）
 *
 * @author <a href="https://github.com/eyeskeeper">冉森</a>
 */
@RestController
@RequestMapping("/wallet")
@Tag(name = "钱包")
@Slf4j
public class WalletController {

    @Resource
    private WalletService walletService;

    @Resource
    private UserService userService;

    @GetMapping
    @Operation(summary = "余额与流水", description = "现金余额（分）+ 喵币余额 + 现金流水：充值/兑换/押金/退还/奖池分得均可查")
    public BaseResponse<WalletVO> wallet(@RequestParam(value = "current", defaultValue = "1") int current,
                                         @RequestParam(value = "pageSize", defaultValue = "10") int pageSize,
                                         HttpServletRequest servletRequest) {
        User user = userService.getLoginUser(servletRequest);
        return ResultUtils.success(walletService.walletDetail(user.getId(), current, pageSize));
    }

    @PostMapping("/exchange-coins")
    @Operation(summary = "现金兑换喵币", description = "现金余额 1:1 兑换喵币（1 分 = 1 喵币，单向不可回兑）；单事务原子扣现金，余额不足拒绝，返回兑换后的喵币余额")
    public BaseResponse<Long> exchangeCoins(@Valid @RequestBody ExchangeCoinsRequest request,
                                            HttpServletRequest servletRequest) {
        User user = userService.getLoginUser(servletRequest);
        return ResultUtils.success(walletService.exchangeCentsToCoins(user.getId(), request.getAmountCents()));
    }
}
