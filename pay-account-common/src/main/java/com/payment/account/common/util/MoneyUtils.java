package com.payment.account.common.util; // 工具类所在包

import java.math.BigDecimal; // 高精度金额类型
import java.math.RoundingMode; // 舍入模式枚举

/**
 * 金额工具类。
 */
public final class MoneyUtils {

    public static final RoundingMode ROUND = RoundingMode.HALF_UP; // 默认四舍五入模式
    public static final int MONEY_SCALE = 2; // 金额小数位数

    private MoneyUtils() { // 私有构造，禁止实例化
    }

    /**
     * 规范化金额精度
     *
     * @param amount 原始金额
     * @return 保留两位小数的金额
     */
    public static BigDecimal normalize(BigDecimal amount) {
        if (amount == null) { // 金额不能为空
            throw new IllegalArgumentException("amount must not be null"); // 抛出参数异常
        }
        return amount.setScale(MONEY_SCALE, ROUND); // 按默认精度与舍入模式格式化
    }

    /**
     * 断言金额非负
     *
     * @param amount 待校验金额
     */
    public static void assertNonNegative(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) < 0) { // 为空或小于零则非法
            throw new IllegalArgumentException("amount must be non-negative"); // 抛出参数异常
        }
    }

    /**
     * 断言金额为正
     *
     * @param amount 待校验金额
     */
    public static void assertPositive(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) { // 为空或小于等于零则非法
            throw new IllegalArgumentException("amount must be positive"); // 抛出参数异常
        }
    }
}
