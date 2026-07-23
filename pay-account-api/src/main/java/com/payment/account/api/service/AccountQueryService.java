package com.payment.account.api.service;

import com.payment.account.api.dto.ApiDtos.AccountEntryDto;
import com.payment.account.api.dto.ApiDtos.BalanceDto;
import com.payment.account.api.dto.ApiDtos.VoucherDto;
import com.payment.account.api.query.AccountQueries.AccountEntriesQuery;
import com.payment.account.api.query.AccountQueries.BalanceQuery;
import com.payment.account.api.query.LedgerQueries.TrialBalanceQuery;
import com.payment.account.api.query.LedgerQueries.VoucherQuery;
import com.payment.account.api.result.ApiResults.PageResult;
import com.payment.account.api.result.ApiResults.TrialBalanceResult;

public interface AccountQueryService {
    BalanceDto getBalance(BalanceQuery query);

    PageResult<AccountEntryDto> listEntries(AccountEntriesQuery query);

    VoucherDto getVoucher(VoucherQuery query);

    TrialBalanceResult getTrialBalance(TrialBalanceQuery query);
}
