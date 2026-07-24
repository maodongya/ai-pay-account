package com.payment.account.core.service.impl; // 账户查询服务实现包

import com.payment.account.api.dto.ApiDtos.AccountEntryDto; // 子账分录 DTO
import com.payment.account.api.dto.ApiDtos.BalanceDto; // 余额 DTO
import com.payment.account.api.dto.ApiDtos.LedgerEntryDto; // 总账分录 DTO
import com.payment.account.api.dto.ApiDtos.VoucherDto; // 凭证 DTO
import com.payment.account.api.query.AccountQueries.AccountEntriesQuery; // 分录查询条件
import com.payment.account.api.query.AccountQueries.BalanceQuery; // 余额查询条件
import com.payment.account.api.query.LedgerQueries.TrialBalanceQuery; // 试算平衡查询条件
import com.payment.account.api.query.LedgerQueries.VoucherQuery; // 凭证查询条件
import com.payment.account.api.result.ApiResults.PageResult; // 分页结果
import com.payment.account.api.result.ApiResults.TrialBalanceResult; // 试算平衡结果
import com.payment.account.api.service.AccountQueryService; // 查询服务接口
import com.payment.account.common.enums.BalanceBucket; // 余额桶枚举
import com.payment.account.common.enums.BizType; // 业务类型
import com.payment.account.common.enums.EntryDirection; // 分录方向
import com.payment.account.common.exception.AccountErrorCode; // 错误码
import com.payment.account.common.exception.BizException; // 业务异常
import com.payment.account.core.support.AccountResolver; // 账户解析
import com.payment.account.core.time.AccountingClock; // 会计时钟
import com.payment.account.domain.entity.AccountBalanceEntity; // 余额实体
import com.payment.account.domain.entity.AccountEntryEntity; // 子账分录实体
import com.payment.account.domain.entity.AccountTransactionEntity; // 交易实体
import com.payment.account.domain.entity.LedgerEntryEntity; // 总账分录实体
import com.payment.account.domain.repository.AccountBalanceRepository; // 余额仓储
import com.payment.account.domain.repository.AccountEntryRepository; // 子账仓储
import com.payment.account.domain.repository.AccountTransactionRepository; // 交易仓储
import com.payment.account.domain.repository.LedgerEntryRepository; // 总账仓储
import java.math.BigDecimal; // 金额
import java.time.Instant; // 时间戳
import java.time.LocalDate; // 会计日
import java.time.ZoneOffset; // UTC 偏移
import java.util.List; // 列表
import org.springframework.stereotype.Service; // Spring 服务

@Service // 注册为 Spring Bean
public class AccountQueryServiceImpl implements AccountQueryService { // 账户查询服务实现
    private final AccountBalanceRepository balanceRepository; // 余额快照查询
    private final AccountEntryRepository entryRepository; // 子账流水查询
    private final AccountTransactionRepository transactionRepository; // 交易头查询
    private final LedgerEntryRepository ledgerEntryRepository; // 总账分录查询
    private final AccountResolver accountResolver; // 账户存在性校验
    private final AccountingClock accountingClock; // 默认会计日

    public AccountQueryServiceImpl(AccountBalanceRepository balanceRepository, // 构造注入余额仓储
                                   AccountEntryRepository entryRepository, // 构造注入分录仓储
                                   AccountTransactionRepository transactionRepository, // 构造注入交易仓储
                                   LedgerEntryRepository ledgerEntryRepository, // 构造注入总账仓储
                                   AccountResolver accountResolver, // 构造注入账户解析器
                                   AccountingClock accountingClock) { // 构造注入会计时钟
        this.balanceRepository = balanceRepository; // 赋值
        this.entryRepository = entryRepository; // 赋值
        this.transactionRepository = transactionRepository; // 赋值
        this.ledgerEntryRepository = ledgerEntryRepository; // 赋值
        this.accountResolver = accountResolver; // 赋值
        this.accountingClock = accountingClock; // 赋值
    }

    @Override
    public BalanceDto getBalance(BalanceQuery query) { // 查询账户余额快照
        if (query == null || query.tenantId() == null || query.accountNo() == null) { // 参数完整性校验
            throw new BizException(AccountErrorCode.INVALID_ARGUMENT, "Balance query is incomplete"); // 参数不完整
        }
        accountResolver.requireAccount(query.tenantId(), query.accountNo()); // 确认账户存在
        AccountBalanceEntity balance = balanceRepository.findByAccountNo(query.tenantId(), query.accountNo()) // 读余额表
                .orElseThrow(() -> new BizException(AccountErrorCode.ACCOUNT_NOT_FOUND)); // 无余额记录则报错
        BigDecimal total = balance.getAvailableBalance() // 总余额 = 可用
                .add(balance.getFrozenBalance()) // + 冻结
                .add(balance.getInTransitBalance()); // + 在途
        return new BalanceDto( // 组装返回 DTO
                balance.getAccountNo(), // 账户号
                "CNY", // 币种（当前硬编码，TODO: 读账户表 currency）
                total, // 总余额
                balance.getAvailableBalance(), // 可用余额
                balance.getFrozenBalance(), // 冻结余额
                balance.getInTransitBalance(), // 在途余额
                balance.getVersion(), // 乐观锁版本
                balance.getAccountingDate(), // 会计日
                Instant.now(), // 查询时间
                query.consistency().name()); // 一致性级别 STRONG/EVENTUAL
    }

    @Override
    public PageResult<AccountEntryDto> listEntries(AccountEntriesQuery query) { // 分页查询子账流水
        accountResolver.requireAccount(query.tenantId(), query.accountNo()); // 校验账户
        List<AccountEntryEntity> entries = entryRepository.findByAccountNo( // 按账户+时间范围查流水
                query.tenantId(), query.accountNo(), query.from(), query.to(), query.limit());
        List<AccountEntryDto> items = entries.stream().map(this::toEntryDto).toList(); // 实体转 DTO
        return new PageResult<>(items, null, false, Instant.now()); // 返回分页结果（游标暂未实现）
    }

    @Override
    public VoucherDto getVoucher(VoucherQuery query) { // 按凭证号查总账凭证
        List<LedgerEntryEntity> ledgerEntries = ledgerEntryRepository.findByVoucherNo(query.tenantId(), query.voucherNo()); // 查总账行
        if (ledgerEntries.isEmpty()) { // 无记录
            throw new BizException(AccountErrorCode.TRANSACTION_NOT_FOUND); // 凭证不存在
        }
        String transactionNo = ledgerEntries.get(0).getTransactionNo(); // 从首行取交易号
        AccountTransactionEntity txn = transactionRepository.findByTransactionNo(query.tenantId(), transactionNo) // 查交易头
                .orElseThrow(() -> new BizException(AccountErrorCode.TRANSACTION_NOT_FOUND)); // 交易不存在
        List<LedgerEntryDto> lines = ledgerEntries.stream().map(this::toLedgerDto).toList(); // 总账行转 DTO
        return new VoucherDto( // 组装凭证 DTO
                query.voucherNo(), // 凭证号
                transactionNo, // 交易号
                txn.getRequestId(), // 请求 ID
                txn.getBizNo(), // 业务单号
                BizType.valueOf(txn.getBizType()), // 业务类型
                txn.getEventType(), // 事件类型
                txn.getAccountingDate(), // 会计日
                txn.getStatus(), // 交易状态
                null, // 扩展字段占位
                Long.toString(ledgerEntries.get(0).getRuleVersion()), // 规则版本
                lines, // 总账分录行列表
                ledgerEntries.get(0).getCreatedAt().toInstant(ZoneOffset.UTC)); // 凭证创建时间
    }

    @Override
    public TrialBalanceResult getTrialBalance(TrialBalanceQuery query) { // 总账试算平衡
        LocalDate accountingDate = query.accountingDate() == null // 若未指定会计日
                ? accountingClock.accountingDate() : query.accountingDate(); // 使用当前会计日
        List<LedgerEntryEntity> entries = ledgerEntryRepository.findByAccountingDate( // 按会计日查总账
                query.tenantId(), accountingDate, query.currency());
        BigDecimal debitTotal = BigDecimal.ZERO; // 借方合计初始化
        BigDecimal creditTotal = BigDecimal.ZERO; // 贷方合计初始化
        for (LedgerEntryEntity entry : entries) { // 遍历总账分录
            if ("DEBIT".equals(entry.getDirection())) { // 借方行
                debitTotal = debitTotal.add(entry.getAmount()); // 累加借方
            } else { // 贷方行
                creditTotal = creditTotal.add(entry.getAmount()); // 累加贷方
            }
        }
        return new TrialBalanceResult( // 返回试算结果
                accountingDate, // 会计日
                query.currency(), // 币种过滤条件
                debitTotal, // 借方总额
                creditTotal, // 贷方总额
                debitTotal.compareTo(creditTotal) == 0, // 是否平衡
                Instant.now()); // 查询时间
    }

    private AccountEntryDto toEntryDto(AccountEntryEntity entry) { // 子账实体转 DTO
        AccountTransactionEntity txn = transactionRepository // 关联交易头以取 bizNo
                .findByTransactionNo(entry.getTenantId(), entry.getTransactionNo())
                .orElse(null); // 找不到则 null
        return new AccountEntryDto( // 组装 DTO
                entry.getEntryId(), // 分录 ID
                entry.getTransactionNo(), // 交易号
                "V" + entry.getTransactionNo(), // 凭证号（约定 V+交易号）
                entry.getAccountNo(), // 账户号
                txn == null ? null : txn.getBizNo(), // 业务单号
                txn == null ? null : BizType.valueOf(txn.getBizType()), // 业务类型
                EntryDirection.valueOf(entry.getDirection()), // 借贷方向
                BalanceBucket.valueOf(entry.getBalanceComponent()), // 余额桶
                entry.getAmount(), // 金额
                "CNY", // 币种（硬编码）
                entry.getBalanceBefore(), // 变动前余额
                entry.getBalanceAfter(), // 变动后余额
                entry.getCounterpartyAccountNo(), // 对手方账户
                null, // 扩展占位
                entry.getAccountingDate(), // 会计日
                entry.getPostedAt().toInstant(ZoneOffset.UTC)); // 过账时间
    }

    private LedgerEntryDto toLedgerDto(LedgerEntryEntity entry) { // 总账实体转 DTO
        return new LedgerEntryDto( // 组装总账行 DTO
                entry.getLedgerEntryId(), // 总账分录 ID
                entry.getEntrySeq(), // 行序号
                null, // 科目名称占位
                entry.getSubjectCode(), // 科目编码
                EntryDirection.valueOf(entry.getDirection()), // 借贷方向
                entry.getAmount(), // 金额
                entry.getCurrency(), // 币种
                BalanceBucket.AVAILABLE, // 余额桶（总账层默认可用）
                null); // 扩展占位
    }
}
