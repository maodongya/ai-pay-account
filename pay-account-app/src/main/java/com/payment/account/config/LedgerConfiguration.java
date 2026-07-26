package com.payment.account.config; // 配置类包

import com.payment.account.common.id.IdGenerator; // 分布式 ID 生成器
import com.payment.account.domain.repository.LedgerEntryRepository; // 总账分录仓储
import com.payment.account.ledger.balance.DebitCreditBalanceValidator; // 借贷平衡校验器
import com.payment.account.ledger.posting.DefaultLedgerPoster; // 默认记账实现
import com.payment.account.ledger.posting.LedgerPoster; // 记账接口
import com.payment.account.ledger.rule.DefaultSubjectMapping; // 默认科目映射
import com.payment.account.ledger.rule.SubjectMapping; // 科目映射接口
import org.springframework.context.annotation.Bean; // 声明 Spring Bean
import org.springframework.context.annotation.Configuration; // 标记配置类

@Configuration // 总账记账相关 Bean 配置
public class LedgerConfiguration { // 装配校验器、科目映射与记账器

    @Bean // 注册借贷平衡校验 Bean
    DebitCreditBalanceValidator debitCreditBalanceValidator() { // 无依赖构造
        return new DebitCreditBalanceValidator(); // 返回校验器实例
    }

    @Bean // 注册科目映射 Bean
    SubjectMapping subjectMapping() { // 默认科目规则
        return new DefaultSubjectMapping(); // 返回默认实现
    }

    @Bean // 注册记账器 Bean
    LedgerPoster ledgerPoster(LedgerEntryRepository ledgerEntryRepository, // 总账持久化
                              DebitCreditBalanceValidator validator, // 借贷校验
                              IdGenerator idGenerator) { // 分录 ID 生成
        return new DefaultLedgerPoster(ledgerEntryRepository, validator, () -> "LE" + idGenerator.nextStringId()); // 前缀 LE 的分录号
    }
}
