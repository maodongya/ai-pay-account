package com.payment.account.config;

import com.payment.account.common.id.IdGenerator;
import com.payment.account.domain.repository.LedgerEntryRepository;
import com.payment.account.ledger.balance.DebitCreditBalanceValidator;
import com.payment.account.ledger.posting.DefaultLedgerPoster;
import com.payment.account.ledger.posting.LedgerPoster;
import com.payment.account.ledger.rule.DefaultSubjectMapping;
import com.payment.account.ledger.rule.SubjectMapping;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class LedgerConfiguration {

    @Bean
    DebitCreditBalanceValidator debitCreditBalanceValidator() {
        return new DebitCreditBalanceValidator();
    }

    @Bean
    SubjectMapping subjectMapping() {
        return new DefaultSubjectMapping();
    }

    @Bean
    LedgerPoster ledgerPoster(LedgerEntryRepository ledgerEntryRepository,
                              DebitCreditBalanceValidator validator,
                              IdGenerator idGenerator) {
        return new DefaultLedgerPoster(ledgerEntryRepository, validator, () -> "LE" + idGenerator.nextStringId());
    }
}
