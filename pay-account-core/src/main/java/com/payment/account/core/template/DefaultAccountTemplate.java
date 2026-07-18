package com.payment.account.core.template; // 声明当前类所属包为账户模板包

import com.payment.account.common.enums.AccountType; // 引入账户类型枚举
import com.payment.account.common.enums.OwnerType; // 引入主体类型枚举

import java.util.EnumMap; // 引入枚举键映射容器
import java.util.List; // 引入列表接口
import java.util.Map; // 引入映射接口

/**
 * 各主体类型默认开通的逻辑账户。
 */
public final class DefaultAccountTemplate { // 默认开户模板工具类，禁止继承

    private static final Map<OwnerType, List<AccountType>> TEMPLATE = new EnumMap<>(OwnerType.class); // 主体类型到默认账户类型列表的静态模板

    static { // 静态初始化块，加载各主体默认账户配置
        TEMPLATE.put(OwnerType.PLATFORM, List.of( // 平台主体默认开通以下账户
                AccountType.PLATFORM_RESERVE, // 平台备付金账户
                AccountType.PLATFORM_FEE_INCOME, // 平台手续费收入账户
                AccountType.PLATFORM_MARKETING)); // 平台营销账户
        TEMPLATE.put(OwnerType.MERCHANT, List.of( // 商户主体默认开通以下账户
                AccountType.MERCHANT_SETTLE, // 商户待结算账户
                AccountType.MERCHANT_FROZEN)); // 商户冻结账户
        TEMPLATE.put(OwnerType.USER, List.of(AccountType.USER_WALLET)); // 用户主体默认开通钱包账户
    }

    private DefaultAccountTemplate() { // 私有构造，禁止实例化
    }

    public static List<AccountType> accountTypesFor(OwnerType ownerType) { // 按主体类型返回应开通的账户类型列表
        List<AccountType> types = TEMPLATE.get(ownerType); // 从模板中读取对应账户类型列表
        if (types == null || types.isEmpty()) { // 若未配置或配置为空
            throw new IllegalArgumentException("No account template for " + ownerType); // 抛出非法参数异常
        }
        return types; // 返回该主体默认账户类型列表
    }
}
