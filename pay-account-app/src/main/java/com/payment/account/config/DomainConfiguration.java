package com.payment.account.config;

import com.payment.account.domain.mapper.AccountBalanceMapper;
import com.payment.account.domain.mapper.AccountEntryMapper;
import com.payment.account.domain.mapper.AccountMapper;
import com.payment.account.domain.mapper.AccountOwnerMapper;
import com.payment.account.domain.mapper.AccountTransactionMapper;
import com.payment.account.domain.mapper.FreezeRecordMapper;
import com.payment.account.domain.mapper.LedgerEntryMapper;
import com.payment.account.domain.mapper.OutboxEventMapper;
import com.payment.account.domain.repository.AccountBalanceRepository;
import com.payment.account.domain.repository.AccountEntryRepository;
import com.payment.account.domain.repository.AccountOwnerRepository;
import com.payment.account.domain.repository.AccountRepository;
import com.payment.account.domain.repository.AccountTransactionRepository;
import com.payment.account.domain.repository.FreezeRecordRepository;
import com.payment.account.domain.repository.LedgerEntryRepository;
import com.payment.account.domain.repository.OutboxEventRepository;
import com.payment.account.domain.repository.impl.AccountBalanceRepositoryImpl;
import com.payment.account.domain.repository.impl.AccountEntryRepositoryImpl;
import com.payment.account.domain.repository.impl.AccountOwnerRepositoryImpl;
import com.payment.account.domain.repository.impl.AccountRepositoryImpl;
import com.payment.account.domain.repository.impl.AccountTransactionRepositoryImpl;
import com.payment.account.domain.repository.impl.FreezeRecordRepositoryImpl;
import com.payment.account.domain.repository.impl.LedgerEntryRepositoryImpl;
import com.payment.account.domain.repository.impl.OutboxEventRepositoryImpl;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DomainConfiguration {

    @Bean
    AccountOwnerRepository accountOwnerRepository(AccountOwnerMapper mapper) {
        return new AccountOwnerRepositoryImpl(mapper);
    }

    @Bean
    AccountRepository accountRepository(AccountMapper mapper) {
        return new AccountRepositoryImpl(mapper);
    }

    @Bean
    AccountBalanceRepository accountBalanceRepository(AccountBalanceMapper mapper) {
        return new AccountBalanceRepositoryImpl(mapper);
    }

    @Bean
    AccountTransactionRepository accountTransactionRepository(AccountTransactionMapper mapper) {
        return new AccountTransactionRepositoryImpl(mapper);
    }

    @Bean
    AccountEntryRepository accountEntryRepository(AccountEntryMapper mapper) {
        return new AccountEntryRepositoryImpl(mapper);
    }

    @Bean
    LedgerEntryRepository ledgerEntryRepository(LedgerEntryMapper mapper) {
        return new LedgerEntryRepositoryImpl(mapper);
    }

    @Bean
    FreezeRecordRepository freezeRecordRepository(FreezeRecordMapper mapper) {
        return new FreezeRecordRepositoryImpl(mapper);
    }

    @Bean
    OutboxEventRepository outboxEventRepository(OutboxEventMapper mapper) {
        return new OutboxEventRepositoryImpl(mapper);
    }
}
