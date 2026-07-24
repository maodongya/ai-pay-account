package com.payment.account.core.support; // 账户解析支持类包

import com.payment.account.common.enums.AccountType; // 账户类型
import com.payment.account.common.enums.OwnerType; // 主体类型
import com.payment.account.common.exception.AccountErrorCode; // 错误码
import com.payment.account.common.exception.BizException; // 业务异常
import com.payment.account.domain.entity.AccountEntity; // 账户实体
import com.payment.account.domain.repository.AccountRepository; // 账户仓储
import java.util.List; // 列表
import org.springframework.stereotype.Component; // Spring 组件

@Component // 注册为 Spring 组件
public class AccountResolver { // 账户解析器：按账号或主体定位账户
    private final AccountRepository accountRepository; // 账户仓储

    public AccountResolver(AccountRepository accountRepository) { // 构造注入
        this.accountRepository = accountRepository; // 保存仓储
    }

    public AccountEntity requireAccount(String tenantId, String accountNo) { // 按账户号查找，不存在则异常
        return accountRepository.findByAccountNo(tenantId, accountNo) // 查询账户
                .orElseThrow(() -> new BizException(AccountErrorCode.ACCOUNT_NOT_FOUND)); // 未找到抛 ACCOUNT_NOT_FOUND
    }

    public AccountEntity requireOwnerAccount(String tenantId, OwnerType ownerType, String ownerId, // 按主体+类型+币种找唯一账户
                                             AccountType accountType, String currency) {
        List<AccountEntity> accounts = accountRepository.findByOwner( // 按 owner 维度查询
                tenantId, ownerType.name(), ownerId, accountType.name(), currency);
        if (accounts.isEmpty()) { // 无匹配账户
            throw new BizException(AccountErrorCode.ACCOUNT_NOT_FOUND); // 账户不存在
        }
        if (accounts.size() > 1) { // 匹配到多个账户
            throw new BizException(AccountErrorCode.INVALID_ARGUMENT, "Multiple accounts matched"); // 数据歧义
        }
        return accounts.get(0); // 返回唯一账户
    }
}
