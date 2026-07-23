package com.payment.account.ledger.posting;

import com.payment.account.domain.entity.LedgerEntryEntity;
import com.payment.account.domain.repository.LedgerEntryRepository;
import com.payment.account.ledger.balance.DebitCreditBalanceValidator;
import com.payment.account.ledger.model.DoubleEntryVoucher;
import com.payment.account.ledger.model.LedgerLine;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;
import org.springframework.transaction.annotation.Transactional;

public final class DefaultLedgerPoster implements LedgerPoster {
    private final LedgerEntryRepository repository;
    private final DebitCreditBalanceValidator validator;
    private final Supplier<String> entryIdGenerator;

    public DefaultLedgerPoster(LedgerEntryRepository repository, DebitCreditBalanceValidator validator,
                               Supplier<String> entryIdGenerator) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.validator = Objects.requireNonNull(validator, "validator");
        this.entryIdGenerator = Objects.requireNonNull(entryIdGenerator, "entryIdGenerator");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<LedgerEntryEntity> post(DoubleEntryVoucher voucher) {
        Objects.requireNonNull(voucher, "voucher");
        validator.validate(voucher);
        if (!repository.findByVoucherNo(voucher.tenantId(), voucher.voucherNo()).isEmpty()) {
            throw new IllegalStateException("voucher already posted: " + voucher.voucherNo());
        }
        LocalDateTime now = LocalDateTime.now();
        List<LedgerEntryEntity> entries = new ArrayList<>(voucher.lines().size());
        for (LedgerLine line : voucher.lines()) {
            LedgerEntryEntity entity = toEntity(voucher, line, now);
            repository.save(entity);
            entries.add(entity);
        }
        return List.copyOf(entries);
    }

    private LedgerEntryEntity toEntity(DoubleEntryVoucher voucher, LedgerLine line, LocalDateTime now) {
        LedgerEntryEntity entity = new LedgerEntryEntity();
        entity.setTenantId(voucher.tenantId()); entity.setLedgerEntryId(entryIdGenerator.get());
        entity.setVoucherNo(voucher.voucherNo()); entity.setEntrySeq(line.sequence());
        entity.setTransactionNo(voucher.transactionNo()); entity.setAccountEntryId(line.accountEntryId());
        entity.setSubjectCode(line.subjectCode()); entity.setDirection(line.direction().name());
        entity.setAmount(line.amount()); entity.setCurrency(line.currency());
        entity.setAccountingDate(voucher.accountingDate()); entity.setAccountingPeriod(voucher.accountingPeriod());
        entity.setRuleVersion(voucher.ruleVersion()); entity.setErpSyncStatus("NEW");
        entity.setCreatedAt(now); entity.setUpdatedAt(now);
        return entity;
    }
}
