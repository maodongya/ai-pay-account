package com.payment.account.config; // 配置类包

import com.payment.account.domain.mapper.AccountBalanceMapper; // 账户余额 Mapper
import com.payment.account.domain.mapper.AccountEntryMapper; // 账户分录 Mapper
import com.payment.account.domain.mapper.AccountMapper; // 账户 Mapper
import com.payment.account.domain.mapper.AccountOwnerMapper; // 账户主体 Mapper
import com.payment.account.domain.mapper.AccountTransactionMapper; // 账户交易 Mapper
import com.payment.account.domain.mapper.FreezeRecordMapper; // 冻结记录 Mapper
import com.payment.account.domain.mapper.LedgerEntryMapper; // 总账分录 Mapper
import com.payment.account.domain.mapper.InboxMessageMapper;
import com.payment.account.domain.mapper.OutboxEventMapper; // 发件箱事件 Mapper
import com.payment.account.domain.repository.AccountBalanceRepository; // 余额仓储接口
import com.payment.account.domain.repository.AccountEntryRepository; // 账户分录仓储接口
import com.payment.account.domain.repository.AccountOwnerRepository; // 主体仓储接口
import com.payment.account.domain.repository.AccountRepository; // 账户仓储接口
import com.payment.account.domain.repository.AccountTransactionRepository; // 交易仓储接口
import com.payment.account.domain.repository.FreezeRecordRepository; // 冻结仓储接口
import com.payment.account.domain.repository.LedgerEntryRepository; // 总账分录仓储接口
import com.payment.account.domain.repository.InboxMessageRepository;
import com.payment.account.domain.repository.OutboxEventRepository; // 发件箱仓储接口
import com.payment.account.domain.repository.impl.AccountBalanceRepositoryImpl; // 余额仓储实现
import com.payment.account.domain.repository.impl.AccountEntryRepositoryImpl; // 账户分录仓储实现
import com.payment.account.domain.repository.impl.AccountOwnerRepositoryImpl; // 主体仓储实现
import com.payment.account.domain.repository.impl.AccountRepositoryImpl; // 账户仓储实现
import com.payment.account.domain.repository.impl.AccountTransactionRepositoryImpl; // 交易仓储实现
import com.payment.account.domain.repository.impl.FreezeRecordRepositoryImpl; // 冻结仓储实现
import com.payment.account.domain.repository.impl.LedgerEntryRepositoryImpl; // 总账分录仓储实现
import com.payment.account.domain.repository.impl.InboxMessageRepositoryImpl;
import com.payment.account.domain.repository.impl.OutboxEventRepositoryImpl; // 发件箱仓储实现
import org.springframework.context.annotation.Bean; // 声明 Spring Bean
import org.springframework.context.annotation.Configuration; // 标记配置类

@Configuration // 领域层仓储 Bean 配置
public class DomainConfiguration { // 将 Mapper 装配为 Repository 实现

    @Bean // 注册主体仓储 Bean
    AccountOwnerRepository accountOwnerRepository(AccountOwnerMapper mapper) { // 注入 Mapper 构造实现
        return new AccountOwnerRepositoryImpl(mapper); // 返回仓储实例
    }

    @Bean // 注册账户仓储 Bean
    AccountRepository accountRepository(AccountMapper mapper) { // 注入账户 Mapper
        return new AccountRepositoryImpl(mapper); // 返回账户仓储
    }

    @Bean // 注册余额仓储 Bean
    AccountBalanceRepository accountBalanceRepository(AccountBalanceMapper mapper) { // 注入余额 Mapper
        return new AccountBalanceRepositoryImpl(mapper); // 返回余额仓储
    }

    @Bean // 注册交易仓储 Bean
    AccountTransactionRepository accountTransactionRepository(AccountTransactionMapper mapper) { // 注入交易 Mapper
        return new AccountTransactionRepositoryImpl(mapper); // 返回交易仓储
    }

    @Bean // 注册账户分录仓储 Bean
    AccountEntryRepository accountEntryRepository(AccountEntryMapper mapper) { // 注入分录 Mapper
        return new AccountEntryRepositoryImpl(mapper); // 返回分录仓储
    }

    @Bean // 注册总账分录仓储 Bean
    LedgerEntryRepository ledgerEntryRepository(LedgerEntryMapper mapper) { // 注入总账 Mapper
        return new LedgerEntryRepositoryImpl(mapper); // 返回总账仓储
    }

    @Bean // 注册冻结记录仓储 Bean
    FreezeRecordRepository freezeRecordRepository(FreezeRecordMapper mapper) { // 注入冻结 Mapper
        return new FreezeRecordRepositoryImpl(mapper); // 返回冻结仓储
    }

    @Bean // 注册发件箱仓储 Bean
    OutboxEventRepository outboxEventRepository(OutboxEventMapper mapper) { // 注入发件箱 Mapper
        return new OutboxEventRepositoryImpl(mapper); // 返回发件箱仓储
    }

    @Bean
    InboxMessageRepository inboxMessageRepository(InboxMessageMapper mapper) {
        return new InboxMessageRepositoryImpl(mapper);
    }
}
