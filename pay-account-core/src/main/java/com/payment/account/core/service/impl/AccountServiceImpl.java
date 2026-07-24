package com.payment.account.core.service.impl;

import com.payment.account.api.command.AccountCommands.OpenAccountCommand;
import com.payment.account.api.dto.ApiDtos.AccountDto;
import com.payment.account.api.query.AccountQueries.AccountsByOwnerQuery;
import com.payment.account.api.result.ApiResults.OpenAccountResult;
import com.payment.account.api.service.AccountService;
import com.payment.account.common.enums.AccountStatus;
import com.payment.account.common.enums.AccountType;
import com.payment.account.common.enums.BizType;
import com.payment.account.common.enums.OwnerType;
import com.payment.account.common.exception.AccountErrorCode;
import com.payment.account.common.exception.BizException;
import com.payment.account.common.id.AccountNoGenerator;
import com.payment.account.common.id.IdGenerator;
import com.payment.account.common.money.MoneyUtils;
import com.payment.account.core.time.AccountingClock;
import com.payment.account.domain.entity.AccountBalanceEntity;
import com.payment.account.domain.entity.AccountEntity;
import com.payment.account.domain.entity.AccountOwnerEntity;
import com.payment.account.domain.entity.AccountTransactionEntity;
import com.payment.account.domain.repository.AccountBalanceRepository;
import com.payment.account.domain.repository.AccountOwnerRepository;
import com.payment.account.domain.repository.AccountRepository;
import com.payment.account.domain.repository.AccountTransactionRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccountServiceImpl implements AccountService {
    private static final String LEDGER_CELL = "CELL_DEFAULT";

    private final AccountOwnerRepository ownerRepository;
    private final AccountRepository accountRepository;
    private final AccountBalanceRepository balanceRepository;
    private final AccountTransactionRepository transactionRepository;
    private final AccountNoGenerator accountNoGenerator;
    private final IdGenerator idGenerator;
    private final AccountingClock accountingClock;

    public AccountServiceImpl(AccountOwnerRepository ownerRepository,
                              AccountRepository accountRepository,
                              AccountBalanceRepository balanceRepository,
                              AccountTransactionRepository transactionRepository,
                              AccountNoGenerator accountNoGenerator,
                              IdGenerator idGenerator,
                              AccountingClock accountingClock) {
        this.ownerRepository = ownerRepository;
        this.accountRepository = accountRepository;
        this.balanceRepository = balanceRepository;
        this.transactionRepository = transactionRepository;
        this.accountNoGenerator = accountNoGenerator;
        this.idGenerator = idGenerator;
        this.accountingClock = accountingClock;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OpenAccountResult openAccount(OpenAccountCommand command) {
        String currency = MoneyUtils.normalizeCurrency(command.currency());
        String digest = Integer.toHexString(Objects.hash(
                command.ownerType(), command.ownerId(), command.accountType(), currency,
                command.businessDimension(), command.subAccountDimension()));
        Optional<AccountTransactionEntity> existingTxn = transactionRepository.findByBusinessKey(
                command.context().tenantId(), command.context().bizNo(), BizType.ACCOUNT_OPEN.name());
        if (existingTxn.isPresent()) {
            if (!Objects.equals(existingTxn.get().getRequestDigest(), digest)) {
                throw new BizException(AccountErrorCode.IDEMPOTENCY_CONFLICT);
            }
            AccountEntity account = findOpenedAccount(command, currency)
                    .orElseThrow(() -> new BizException(AccountErrorCode.ACCOUNT_NOT_FOUND));
            return new OpenAccountResult(command.context().requestId(), account.getAccountNo(), toDto(account), true);
        }

        ensureOwner(command);
        List<AccountEntity> existing = accountRepository.findByOwner(
                command.context().tenantId(),
                command.ownerType().name(),
                command.ownerId(),
                command.accountType().name(),
                currency);
        if (!existing.isEmpty()) {
            AccountEntity account = existing.get(0);
            recordOpenTransaction(command, digest, account.getAccountNo());
            return new OpenAccountResult(command.context().requestId(), account.getAccountNo(), toDto(account), true);
        }

        LocalDateTime now = LocalDateTime.ofInstant(accountingClock.now(), ZoneOffset.UTC);
        AccountEntity account = new AccountEntity();
        account.setTenantId(command.context().tenantId());
        account.setAccountId("ACC" + idGenerator.nextStringId());
        account.setAccountNo(accountNoGenerator.next(command.ownerType(), command.accountType()));
        account.setOwnerId(command.ownerId());
        account.setOwnerType(command.ownerType().name());
        account.setAccountType(command.accountType().name());
        account.setBusinessDimension(command.businessDimension());
        account.setCurrency(currency);
        account.setLedgerCellId(LEDGER_CELL);
        account.setNormalBalanceDirection(normalDirection(command.accountType()));
        account.setStatus(AccountStatus.ACTIVE.name());
        account.setOpenedAt(now);
        account.setCreatedAt(now);
        account.setUpdatedAt(now);
        accountRepository.save(account);

        AccountBalanceEntity balance = new AccountBalanceEntity();
        balance.setTenantId(command.context().tenantId());
        balance.setAccountNo(account.getAccountNo());
        balance.setAvailableBalance(BigDecimal.ZERO);
        balance.setFrozenBalance(BigDecimal.ZERO);
        balance.setInTransitBalance(BigDecimal.ZERO);
        balance.setPreviousDayBalance(BigDecimal.ZERO);
        balance.setAccountingDate(accountingClock.accountingDate());
        balance.setVersion(0L);
        balance.setCreatedAt(now);
        balance.setUpdatedAt(now);
        balanceRepository.save(balance);

        recordOpenTransaction(command, digest, account.getAccountNo());
        return new OpenAccountResult(command.context().requestId(), account.getAccountNo(), toDto(account), false);
    }

    @Override
    public List<AccountDto> listAccounts(AccountsByOwnerQuery query) {
        return accountRepository.findByOwner(
                        query.tenantId(),
                        query.ownerType().name(),
                        query.ownerId(),
                        query.accountType() == null ? null : query.accountType().name(),
                        query.currency())
                .stream()
                .map(this::toDto)
                .toList();
    }

    private void ensureOwner(OpenAccountCommand command) {
        if (ownerRepository.findByOwnerKey(
                command.context().tenantId(), command.ownerType().name(), command.ownerId()).isPresent()) {
            return;
        }
        LocalDateTime now = LocalDateTime.ofInstant(accountingClock.now(), ZoneOffset.UTC);
        AccountOwnerEntity owner = new AccountOwnerEntity();
        owner.setTenantId(command.context().tenantId());
        owner.setOwnerId(command.ownerId());
        owner.setOwnerType(command.ownerType().name());
        owner.setStatus(AccountStatus.ACTIVE.name());
        owner.setDataVersion(0L);
        owner.setCreatedAt(now);
        owner.setUpdatedAt(now);
        ownerRepository.save(owner);
    }

    private Optional<AccountEntity> findOpenedAccount(OpenAccountCommand command, String currency) {
        List<AccountEntity> accounts = accountRepository.findByOwner(
                command.context().tenantId(),
                command.ownerType().name(),
                command.ownerId(),
                command.accountType().name(),
                currency);
        return accounts.stream().findFirst();
    }

    private void recordOpenTransaction(OpenAccountCommand command, String digest, String accountNo) {
        if (transactionRepository.findByBusinessKey(
                command.context().tenantId(), command.context().bizNo(), BizType.ACCOUNT_OPEN.name()).isPresent()) {
            return;
        }
        LocalDateTime now = LocalDateTime.ofInstant(accountingClock.now(), ZoneOffset.UTC);
        AccountTransactionEntity txn = new AccountTransactionEntity();
        txn.setTenantId(command.context().tenantId());
        txn.setTransactionNo("TX" + idGenerator.nextStringId());
        txn.setRequestId(command.context().requestId());
        txn.setBizNo(command.context().bizNo());
        txn.setBizType(BizType.ACCOUNT_OPEN.name());
        txn.setEventType("OPEN_ACCOUNT");
        txn.setRequestDigest(digest + ":" + accountNo);
        txn.setLedgerCellId(LEDGER_CELL);
        txn.setOccurredAt(LocalDateTime.ofInstant(command.context().occurredAt(), ZoneOffset.UTC));
        txn.setReceivedAt(now);
        txn.setAccountingDate(accountingClock.accountingDate());
        txn.setStatus("SUCCESS");
        txn.setCreatedAt(now);
        txn.setUpdatedAt(now);
        transactionRepository.save(txn);
    }

    private static String normalDirection(AccountType accountType) {
        return switch (accountType) {
            case PLATFORM_RESERVE, PLATFORM_FEE_INCOME, PLATFORM_MARKETING -> "DEBIT";
            default -> "CREDIT";
        };
    }

    private AccountDto toDto(AccountEntity account) {
        return new AccountDto(
                account.getTenantId(),
                account.getAccountNo(),
                OwnerType.valueOf(account.getOwnerType()),
                account.getOwnerId(),
                AccountType.valueOf(account.getAccountType()),
                account.getCurrency(),
                AccountStatus.valueOf(account.getStatus()),
                account.getOpenedAt().toInstant(ZoneOffset.UTC));
    }
}
