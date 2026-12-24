package com.senze.miaokaka.utils;

/**
 * 金额格式化：内部统一存分（long），用户可见文案统一 ¥ 展示
 *
 * @author <a href="https://github.com/eyeskeeper">冉森</a>
 */
public final class MoneyUtil {

    private MoneyUtil() {
    }

    /**
     * 分 → ¥ 字符串（1250 → "¥12.50"；负数符号前置：-1250 → "-¥12.50"）
     */
    public static String formatYuan(long cents) {
        String sign = cents < 0 ? "-" : "";
        long abs = Math.abs(cents);
        return sign + "¥" + abs / 100 + "." + String.format("%02d", abs % 100);
    }
}
