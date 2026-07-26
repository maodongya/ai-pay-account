package com.payment.account.api.service; // 账户查询服务接口所在包

import com.payment.account.api.dto.ApiDtos.AccountEntryDto; // 子账流水 DTO
import com.payment.account.api.dto.ApiDtos.BalanceDto; // 余额 DTO
import com.payment.account.api.dto.ApiDtos.VoucherDto; // 总账凭证 DTO
import com.payment.account.api.query.AccountQueries.AccountEntriesQuery; // 账户流水分页查询
import com.payment.account.api.query.AccountQueries.BalanceQuery; // 余额查询
import com.payment.account.api.query.LedgerQueries.TrialBalanceQuery; // 试算平衡查询
import com.payment.account.api.query.LedgerQueries.VoucherQuery; // 凭证查询
import com.payment.account.api.result.ApiResults.PageResult; // 分页结果
import com.payment.account.api.result.ApiResults.TrialBalanceResult; // 试算平衡结果

public interface AccountQueryService { // 账户读侧应用服务契约
    BalanceDto getBalance(BalanceQuery query); // 查询账户余额

    PageResult<AccountEntryDto> listEntries(AccountEntriesQuery query); // 分页查询子账流水

    VoucherDto getVoucher(VoucherQuery query); // 查询总账凭证

    TrialBalanceResult getTrialBalance(TrialBalanceQuery query); // 查询试算平衡
}
