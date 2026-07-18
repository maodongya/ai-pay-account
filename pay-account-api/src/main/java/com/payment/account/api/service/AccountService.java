package com.payment.account.api.service; // 服务接口所在包

import com.payment.account.api.dto.AccountDTO; // 账户信息 DTO
import com.payment.account.api.dto.AccountEntryDTO; // 账户流水 DTO
import com.payment.account.api.dto.BalanceDTO; // 账户余额 DTO
import com.payment.account.api.dto.OpenAccountRequest; // 开户请求 DTO
import com.payment.account.api.dto.OpenAccountResult; // 开户结果 DTO
import com.payment.account.common.enums.OwnerType; // 账户主体类型枚举

import java.util.List; // 列表集合类型

/**
 * 账户管理服务契约。
 */
public interface AccountService {

    OpenAccountResult openAccount(OpenAccountRequest request); // 开户

    List<AccountDTO> listAccounts(OwnerType ownerType, Long ownerId); // 查询主体下账户列表

    BalanceDTO getBalance(String accountNo); // 查询账户余额

    List<AccountEntryDTO> listEntries(String accountNo, int limit); // 查询账户流水
}
