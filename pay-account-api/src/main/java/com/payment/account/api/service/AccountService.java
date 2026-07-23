package com.payment.account.api.service;

import com.payment.account.api.command.AccountCommands.OpenAccountCommand;
import com.payment.account.api.dto.ApiDtos.AccountDto;
import com.payment.account.api.query.AccountQueries.AccountsByOwnerQuery;
import com.payment.account.api.result.ApiResults.OpenAccountResult;

import java.util.List;

public interface AccountService {
    OpenAccountResult openAccount(OpenAccountCommand command);

    List<AccountDto> listAccounts(AccountsByOwnerQuery query);
}
