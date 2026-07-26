package com.payment.account.common.money; // 金额工具类所在包

import java.math.BigDecimal; // 高精度金额类型
import java.math.RoundingMode; // 舍入模式
import java.util.Currency; // ISO 4217 币种
import java.util.Locale; // 区域设置（币种大写）
import java.util.Objects; // 对象工具（非空校验）

public final class MoneyUtils { // 金额规范化与校验工具（不可实例化）
    public static final int MAX_SCALE = 4; // 允许的最大小数位数
    public static final int MAX_PRECISION = 20; // 允许的最大有效数字位数
    public static final RoundingMode ROUNDING_MODE = RoundingMode.HALF_UP; // 默认四舍五入

    private MoneyUtils() { // 私有构造：禁止实例化
    }

    public static BigDecimal normalize(BigDecimal amount, String currencyCode) { // 按币种精度规范化金额
        Objects.requireNonNull(amount, "amount"); // 金额不可为空
        String normalizedCurrency = normalizeCurrency(currencyCode); // 规范化币种
        int currencyScale = Currency.getInstance(normalizedCurrency).getDefaultFractionDigits(); // 币种默认小数位
        int scale = currencyScale < 0 ? MAX_SCALE : Math.min(currencyScale, MAX_SCALE); // 取币种精度与上限的较小值
        BigDecimal normalized = amount.setScale(scale, ROUNDING_MODE); // 按 scale 四舍五入
        if (normalized.precision() > MAX_PRECISION) { // 有效位数超限
            throw new IllegalArgumentException("Amount precision exceeds " + MAX_PRECISION); // 抛非法参数异常
        }
        return normalized; // 返回规范化金额
    }

    public static BigDecimal requirePositive(BigDecimal amount, String currencyCode) { // 规范化并校验金额为正
        BigDecimal normalized = normalize(amount, currencyCode); // 先规范化
        if (normalized.compareTo(BigDecimal.ZERO) <= 0) { // 非正数
            throw new IllegalArgumentException("Amount must be greater than zero"); // 抛非法参数异常
        }
        return normalized; // 返回正数金额
    }

    public static BigDecimal requireNonNegative(BigDecimal amount, String currencyCode) { // 规范化并校验金额非负
        BigDecimal normalized = normalize(amount, currencyCode); // 先规范化
        if (normalized.compareTo(BigDecimal.ZERO) < 0) { // 负数
            throw new IllegalArgumentException("Amount must not be negative"); // 抛非法参数异常
        }
        return normalized; // 返回非负金额
    }

    public static String normalizeCurrency(String currencyCode) { // 规范化币种代码
        if (currencyCode == null || currencyCode.isBlank()) { // 空或空白
            throw new IllegalArgumentException("Currency is required"); // 币种必填
        }
        String normalized = currencyCode.trim().toUpperCase(Locale.ROOT); // 去空格并转大写
        Currency.getInstance(normalized); // 校验为合法 ISO 4217 币种（非法则抛异常）
        return normalized; // 返回规范化币种
    }
}
