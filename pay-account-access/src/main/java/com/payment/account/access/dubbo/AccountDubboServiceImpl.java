package com.payment.account.access.dubbo; // Dubbo 接入层：账户管理

import com.payment.account.api.command.AccountCommands.OpenAccountCommand; // 开户命令
import com.payment.account.api.dto.ApiDtos.AccountDto; // 账户 DTO
import com.payment.account.api.dubbo.AccountDubboService; // 账户 Dubbo 接口
import com.payment.account.api.dubbo.RpcContractConstants; // RPC 常量
import com.payment.account.api.query.AccountQueries.AccountsByOwnerQuery; // 按主体查账户
import com.payment.account.api.result.ApiResults.OpenAccountResult; // 开户结果
import com.payment.account.core.service.impl.AccountServiceImpl; // 核心账户服务
import java.util.List; // 列表
import org.apache.dubbo.config.annotation.DubboService; // Dubbo 注解

@DubboService(group = RpcContractConstants.QUERY_GROUP, version = RpcContractConstants.VERSION, retries = 0) // 查询组（开户/列表属读多写少）
public class AccountDubboServiceImpl implements AccountDubboService { // 账户 Dubbo 提供者
    private final AccountServiceImpl accountService; // 本地账户服务

    public AccountDubboServiceImpl(AccountServiceImpl accountService) { // 构造注入
        this.accountService = accountService; // 保存引用
    }

    @Override
    public OpenAccountResult openAccount(OpenAccountCommand command) { // RPC：开户
        return accountService.openAccount(command); // 委托 core
    }

    @Override
    public List<AccountDto> listAccounts(AccountsByOwnerQuery query) { // RPC：按主体列账户
        return accountService.listAccounts(query); // 委托 core
    }
}
