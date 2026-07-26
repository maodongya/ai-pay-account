package com.payment.account.api.service; // 账户写服务接口所在包

import com.payment.account.api.command.AccountCommands.OpenAccountCommand; // 开户命令 DTO
import com.payment.account.api.dto.ApiDtos.AccountDto; // 账户 DTO
import com.payment.account.api.query.AccountQueries.AccountsByOwnerQuery; // 按主体查账户查询对象
import com.payment.account.api.result.ApiResults.OpenAccountResult; // 开户结果 DTO

import java.util.List; // 列表接口

public interface AccountService { // 账户写侧应用服务契约
    OpenAccountResult openAccount(OpenAccountCommand command); // 开户（幂等）

    List<AccountDto> listAccounts(AccountsByOwnerQuery query); // 按主体列出账户
}
