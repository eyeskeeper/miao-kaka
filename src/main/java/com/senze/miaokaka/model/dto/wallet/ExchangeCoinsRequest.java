package com.senze.miaokaka.model.dto.wallet;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * 现金余额兑换喵币请求（1:1）
 *
 * @author <a href="https://github.com/eyeskeeper">冉森</a>
 */
@Data
public class ExchangeCoinsRequest implements Serializable {

    /**
     * 兑换的现金额（分，1 分 = 1 喵币）
     */
    @NotNull(message = "兑换数额不能为空")
    @Min(value = 1, message = "至少兑换 1 分")
    private Long amountCents;

    private static final long serialVersionUID = 1L;
}
