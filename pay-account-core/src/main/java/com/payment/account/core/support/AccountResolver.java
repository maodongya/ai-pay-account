package com.payment.account.core.support; // 声明当前类所属包为核心支撑包

import com.payment.account.common.enums.AccountType; // 引入账户类型枚举
import com.payment.account.common.enums.OwnerType; // 引入主体类型枚举
import com.payment.account.common.exception.AccountErrorCode; // 引入账户业务错误码
import com.payment.account.common.exception.BizException; // 引入业务异常类
import com.payment.account.common.util.AccountNoGenerator; // 引入账户号生成工具
import com.payment.account.domain.entity.AccountEntity; // 引入账户领域实体
import com.payment.account.domain.repository.AccountRepository; // 引入账户仓储接口
import org.springframework.stereotype.Component; // 引入 Spring 组件注解

/**
 * 解析 owner + accountType 对应的 accountNo。
 */
@Component // 注册为 Spring 可注入组件
public class AccountResolver { // 账户号解析与生成辅助类

    private static final String DEFAULT_CURRENCY = "CNY"; // 默认币种为人民币

    private final AccountRepository accountRepository; // 账户数据访问仓储

    public AccountResolver(AccountRepository accountRepository) { // 构造注入账户仓储
        this.accountRepository = accountRepository; // 保存账户仓储引用
    }

    public String requireAccountNo(OwnerType ownerType, long ownerId, AccountType accountType) { // 按主体与账户类型查询账户号，不存在则抛异常
        return accountRepository // 从仓储查询账户
                .findByOwnerAndType(ownerType.getCode(), ownerId, accountType.getCode(), DEFAULT_CURRENCY) // 按主体类型、主体ID、账户类型与币种定位账户
                .map(a -> a.accountNo) // 映射为账户号
                .orElseThrow(() -> new BizException(AccountErrorCode.ACCOUNT_NOT_FOUND, // 未找到时抛出账户不存在异常
                        ownerType + "/" + ownerId + "/" + accountType)); // 异常信息携带查询维度
    }

    public String generateAccountNo(OwnerType ownerType, long ownerId, AccountType accountType) { // 为新账户生成唯一账户号
        return AccountNoGenerator.generate(ownerType, accountType, ownerId, DEFAULT_CURRENCY); // 调用生成器按规则编码账户号
    }

    public AccountEntity requireAccount(OwnerType ownerType, long ownerId, AccountType accountType) { // 按主体与账户类型查询完整账户实体
        return accountRepository // 从仓储查询账户
                .findByOwnerAndType(ownerType.getCode(), ownerId, accountType.getCode(), DEFAULT_CURRENCY) // 按主体类型、主体ID、账户类型与币种定位账户
                .orElseThrow(() -> new BizException(AccountErrorCode.ACCOUNT_NOT_FOUND, // 未找到时抛出账户不存在异常
                        ownerType + "/" + ownerId + "/" + accountType)); // 异常信息携带查询维度
    }
}
