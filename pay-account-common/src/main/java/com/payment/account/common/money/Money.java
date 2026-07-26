package com.payment.account.common.money; // 金额值对象所在包

import java.io.Serializable; // 序列化标记接口
import java.math.BigDecimal; // 高精度金额类型

public record Money(BigDecimal amount, String currency) implements Serializable { // 不可变金额值对象（数值 + 币种）
    public Money { // 紧凑构造器：创建时自动规范化
        currency = MoneyUtils.normalizeCurrency(currency); // 规范化币种代码（大写、合法 ISO 4217）
        amount = MoneyUtils.normalize(amount, currency); // 按币种精度规范化金额
    }

    public static Money positive(BigDecimal amount, String currency) { // 工厂方法：创建正数金额
        return new Money(MoneyUtils.requirePositive(amount, currency), currency); // 校验为正后构造 Money
    }

    public Money add(Money other) { // 同币种金额相加
        requireSameCurrency(other); // 校验币种一致
        return new Money(amount.add(other.amount), currency); // 返回相加后的新 Money
    }

    public Money subtract(Money other) { // 同币种金额相减
        requireSameCurrency(other); // 校验币种一致
        return new Money(amount.subtract(other.amount), currency); // 返回相减后的新 Money
    }

    private void requireSameCurrency(Money other) { // 内部校验：两笔 Money 必须同币种
        if (other == null || !currency.equals(other.currency)) { // 空对象或币种不一致
            throw new IllegalArgumentException("Currency mismatch"); // 抛出非法参数异常
        }
    }
}
