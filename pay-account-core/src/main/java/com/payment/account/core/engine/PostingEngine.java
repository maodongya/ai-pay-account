package com.payment.account.core.engine; // 过账引擎所在包

import com.payment.account.api.command.PostingCommands.PayCommand; // 支付命令 DTO
import com.payment.account.api.command.PostingCommands.RechargeCommand; // 充值命令 DTO
import com.payment.account.api.command.WriteContext; // 写操作上下文（租户、幂等键等）
import com.payment.account.api.result.ApiResults.PostingResult; // 过账结果 DTO
import com.payment.account.common.enums.AccountStatus; // 账户状态枚举
import com.payment.account.common.enums.AccountType; // 账户类型枚举
import com.payment.account.common.enums.BalanceBucket; // 余额桶枚举（可用/冻结/在途）
import com.payment.account.common.enums.BizType; // 业务类型枚举
import com.payment.account.common.enums.EntryDirection; // 分录方向枚举（借/贷）
import com.payment.account.common.enums.OwnerType; // 主体类型枚举
import com.payment.account.common.enums.TxnStatus; // 交易状态枚举
import com.payment.account.common.exception.AccountErrorCode; // 账务错误码
import com.payment.account.common.exception.BizException; // 业务异常
import com.payment.account.common.id.IdGenerator; // 分布式 ID 生成器
import com.payment.account.common.money.MoneyUtils; // 金额校验与规范化工具
import com.payment.account.core.support.AccountResolver; // 账户解析器
import com.payment.account.core.time.AccountingClock; // 会计时钟（会计日）
import com.payment.account.domain.entity.AccountBalanceEntity; // 余额快照实体
import com.payment.account.domain.entity.AccountEntryEntity; // 子账分录实体
import com.payment.account.domain.entity.AccountEntity; // 账户实体
import com.payment.account.domain.entity.AccountTransactionEntity; // 交易头实体
import com.payment.account.domain.repository.AccountBalanceRepository; // 余额仓储
import com.payment.account.domain.repository.AccountEntryRepository; // 子账分录仓储
import com.payment.account.domain.repository.AccountTransactionRepository; // 交易仓储
import com.payment.account.ledger.model.DebitCreditDirection; // 总账借贷方向
import com.payment.account.ledger.model.DoubleEntryVoucher; // 复式记账凭证
import com.payment.account.ledger.model.LedgerLine; // 总账分录行
import com.payment.account.ledger.posting.LedgerPoster; // 总账过账接口
import com.payment.account.ledger.rule.SubjectCodes; // 会计科目常量
import java.math.BigDecimal; // 高精度金额类型
import java.time.Instant; // 时间点
import java.time.LocalDate; // 会计日期
import java.time.LocalDateTime; // 本地日期时间
import java.time.ZoneOffset; // 时区偏移
import java.time.YearMonth; // 年月（用于会计期间）
import java.time.format.DateTimeFormatter; // 日期格式化
import java.util.ArrayList; // 可变列表
import java.util.List; // 列表接口
import java.util.Objects; // 对象工具（hash/equals）
import java.util.Optional; // 可选值容器
import org.springframework.stereotype.Service; // Spring 服务注解
import org.springframework.transaction.annotation.Transactional; // 声明式事务

@Service // 注册为 Spring 单例服务
public class PostingEngine { // 子账 + 总账过账核心引擎
    private static final int MAX_CAS_RETRIES = 5; // CAS 乐观锁最大重试次数
    private static final String LEDGER_CELL = "CELL_DEFAULT"; // 默认账套/账本单元 ID
    private static final long RULE_VERSION = 1L; // 当前记账规则版本号

    private final AccountTransactionRepository transactionRepository; // 交易头持久化
    private final AccountBalanceRepository balanceRepository; // 余额快照持久化
    private final AccountEntryRepository entryRepository; // 子账分录持久化
    private final AccountResolver accountResolver; // 按账号/主体解析账户
    private final LedgerPoster ledgerPoster; // 总账过账器
    private final AccountingClock accountingClock; // 会计日时钟
    private final IdGenerator idGenerator; // 全局 ID 生成器

    public PostingEngine(AccountTransactionRepository transactionRepository, // 构造注入：交易仓储
                         AccountBalanceRepository balanceRepository, // 构造注入：余额仓储
                         AccountEntryRepository entryRepository, // 构造注入：分录仓储
                         AccountResolver accountResolver, // 构造注入：账户解析器
                         LedgerPoster ledgerPoster, // 构造注入：总账过账器
                         AccountingClock accountingClock, // 构造注入：会计时钟
                         IdGenerator idGenerator) { // 构造注入：ID 生成器
        this.transactionRepository = transactionRepository; // 赋值交易仓储
        this.balanceRepository = balanceRepository; // 赋值余额仓储
        this.entryRepository = entryRepository; // 赋值分录仓储
        this.accountResolver = accountResolver; // 赋值账户解析器
        this.ledgerPoster = ledgerPoster; // 赋值总账过账器
        this.accountingClock = accountingClock; // 赋值会计时钟
        this.idGenerator = idGenerator; // 赋值 ID 生成器
    }

    @Transactional(rollbackFor = Exception.class) // 整笔过账在同一数据库事务中，异常则回滚
    public PostingResult recharge(RechargeCommand command) { // 充值过账入口
        WriteContext context = command.context(); // 提取写上下文（租户、业务单号等）
        BigDecimal amount = MoneyUtils.requirePositive(command.amount().value(), command.amount().currency()); // 校验金额为正
        String currency = MoneyUtils.normalizeCurrency(command.amount().currency()); // 规范化币种（如 CNY）
        String digest = digest(context, amount, currency, command.userId()); // 计算请求摘要用于幂等冲突检测
        return executePosting(context, digest, BizType.RECHARGE, "RECHARGE", () -> { // 执行通用过账流程
            AccountEntity userWallet = accountResolver.requireOwnerAccount( // 解析用户钱包账户
                    context.tenantId(), OwnerType.USER, command.userId(), AccountType.USER_WALLET, currency);
            AccountEntity platformReserve = accountResolver.requireOwnerAccount( // 解析平台备付金账户
                    context.tenantId(), OwnerType.PLATFORM, "PLATFORM", AccountType.PLATFORM_RESERVE, currency);
            List<PostingLeg> legs = List.of( // 构造子账两笔分录（借贷同额）
                    new PostingLeg(platformReserve, EntryDirection.DEBIT, amount, userWallet.getAccountNo()), // 平台备付金借方增加
                    new PostingLeg(userWallet, EntryDirection.CREDIT, amount, platformReserve.getAccountNo())); // 用户钱包贷方增加
            List<LedgerLine> ledgerLines = List.of( // 构造总账两笔分录
                    ledgerLine(1, SubjectCodes.CHANNEL_RESERVE, DebitCreditDirection.DEBIT, amount, currency), // 渠道备付金科目借方
                    ledgerLine(2, SubjectCodes.USER_RECEIPTS_IN_ADVANCE, DebitCreditDirection.CREDIT, amount, currency)); // 用户预收科目贷方
            return new PostingPlan(legs, ledgerLines); // 返回完整过账计划
        });
    }

    @Transactional(rollbackFor = Exception.class) // 支付过账同样包裹在事务中
    public PostingResult pay(PayCommand command) { // 支付过账入口
        WriteContext context = command.context(); // 提取写上下文
        BigDecimal amount = MoneyUtils.requirePositive(command.amount().value(), command.amount().currency()); // 校验支付金额为正
        String currency = MoneyUtils.normalizeCurrency(command.amount().currency()); // 规范化币种
        String digest = digest(context, amount, currency, command.userId(), command.merchantId()); // 含商户 ID 的请求摘要
        return executePosting(context, digest, BizType.PAY, "PAY", () -> { // 执行通用过账流程
            AccountEntity userWallet = accountResolver.requireOwnerAccount( // 解析付款方用户钱包
                    context.tenantId(), OwnerType.USER, command.userId(), AccountType.USER_WALLET, currency);
            AccountEntity merchantPayable = accountResolver.requireOwnerAccount( // 解析收款方商户应付账户
                    context.tenantId(), OwnerType.MERCHANT, command.merchantId(), AccountType.MERCHANT_PAYABLE, currency);
            List<PostingLeg> legs = List.of( // 子账：用户减、商户增
                    new PostingLeg(userWallet, EntryDirection.DEBIT, amount, merchantPayable.getAccountNo()), // 用户钱包借方（负债减少）
                    new PostingLeg(merchantPayable, EntryDirection.CREDIT, amount, userWallet.getAccountNo())); // 商户应付贷方（负债增加）
            List<LedgerLine> ledgerLines = List.of( // 总账分录
                    ledgerLine(1, SubjectCodes.USER_RECEIPTS_IN_ADVANCE, DebitCreditDirection.DEBIT, amount, currency), // 冲减用户预收
                    ledgerLine(2, SubjectCodes.MERCHANT_PAYABLE, DebitCreditDirection.CREDIT, amount, currency)); // 增加商户应付
            return new PostingPlan(legs, ledgerLines); // 返回过账计划
        });
    }

    private PostingResult executePosting(WriteContext context, String digest, BizType bizType, String eventType, // 通用过账编排
                                         PostingPlanSupplier planSupplier) { // 由具体场景提供分录计划
        Optional<AccountTransactionEntity> existing = transactionRepository.findByBusinessKey( // 按幂等键查历史交易
                context.tenantId(), context.bizNo(), bizType.name());
        if (existing.isPresent()) { // 若已存在同幂等键记录
            AccountTransactionEntity txn = existing.get(); // 取出已有交易
            if (!Objects.equals(txn.getRequestDigest(), digest)) { // 摘要不一致说明重复键不同请求
                throw new BizException(AccountErrorCode.IDEMPOTENCY_CONFLICT); // 抛幂等冲突
            }
            return toResult(txn, true, voucherNos(txn.getTransactionNo())); // 摘要一致则幂等返回
        }

        LocalDate accountingDate = accountingClock.accountingDate(); // 获取当前会计日
        LocalDateTime now = currentTime(); // 获取当前 UTC 时间
        String transactionNo = "TX" + idGenerator.nextStringId(); // 生成全局唯一交易号
        AccountTransactionEntity txn = new AccountTransactionEntity(); // 新建交易头
        txn.setTenantId(context.tenantId()); // 设置租户
        txn.setTransactionNo(transactionNo); // 设置交易号
        txn.setRequestId(context.requestId()); // 设置请求 ID
        txn.setBizNo(context.bizNo()); // 设置业务单号（幂等键组成部分）
        txn.setBizType(bizType.name()); // 设置业务类型
        txn.setEventType(eventType); // 设置事件类型（RECHARGE/PAY）
        txn.setRequestDigest(digest); // 设置请求摘要
        txn.setLedgerCellId(LEDGER_CELL); // 设置账套
        txn.setOccurredAt(LocalDateTime.ofInstant(context.occurredAt(), java.time.ZoneOffset.UTC)); // 业务发生时间
        txn.setReceivedAt(now); // 系统接收时间
        txn.setAccountingDate(accountingDate); // 会计日
        txn.setStatus("INIT"); // 初始状态：处理中
        txn.setCreatedAt(now); // 创建时间
        txn.setUpdatedAt(now); // 更新时间
        transactionRepository.save(txn); // 持久化 INIT 交易头

        try { // 尝试执行过账主体
            PostingPlan plan = planSupplier.get(); // 获取场景分录计划
            applyPlan(context.tenantId(), transactionNo, accountingDate, now, plan); // 应用子账分录并更新余额
            String voucherNo = voucherNo(transactionNo); // 生成凭证号 V+交易号
            ledgerPoster.post(new DoubleEntryVoucher( // 过总账
                    context.tenantId(), // 租户
                    voucherNo, // 凭证号
                    transactionNo, // 关联交易号
                    accountingDate, // 会计日
                    accountingPeriod(accountingDate), // 会计期间 yyyyMM
                    RULE_VERSION, // 规则版本
                    attachEntryIds(plan.ledgerLines(), transactionNo))); // 附加子账 entry 关联 ID
            txn.setStatus("SUCCESS"); // 标记交易成功
            txn.setUpdatedAt(currentTime()); // 更新修改时间
            transactionRepository.update(txn); // 持久化 SUCCESS 状态
            return toResult(txn, false, List.of(voucherNo)); // 返回首次成功结果
        } catch (RuntimeException error) { // 捕获任意运行时异常
            txn.setStatus("FAILED"); // 标记交易失败
            txn.setFailureCode(error instanceof BizException biz ? biz.getCode() : AccountErrorCode.INTERNAL_ERROR.getCode()); // 记录错误码
            txn.setFailureSummary(error.getMessage()); // 记录错误摘要
            txn.setUpdatedAt(currentTime()); // 更新时间
            transactionRepository.update(txn); // 持久化 FAILED（随后事务回滚会撤销，除非异常发生在 commit 前）
            throw error; // 重新抛出以触发事务回滚
        }
    }

    private void applyPlan(String tenantId, String transactionNo, LocalDate accountingDate, LocalDateTime now, // 批量应用子账腿
                           PostingPlan plan) { // 过账计划
        int seq = 1; // 分录序号从 1 开始
        for (PostingLeg leg : plan.legs()) { // 遍历每条子账腿
            applyLeg(tenantId, transactionNo, seq++, accountingDate, now, leg); // 逐腿 CAS 更新余额并写分录
        }
    }

    private void applyLeg(String tenantId, String transactionNo, int entrySeq, LocalDate accountingDate, // 单腿过账
                          LocalDateTime now, PostingLeg leg) { // 分录腿定义
        for (int attempt = 0; attempt < MAX_CAS_RETRIES; attempt++) { // CAS 重试循环
            AccountEntity account = accountResolver.requireAccount(tenantId, leg.account().getAccountNo()); // 加载账户并校验存在
            ensureActive(account); // 确保账户处于 ACTIVE
            AccountBalanceEntity balance = balanceRepository.findByAccountNo(tenantId, account.getAccountNo()) // 读取余额快照
                    .orElseThrow(() -> new BizException(AccountErrorCode.ACCOUNT_NOT_FOUND));
            BigDecimal before = balance.getAvailableBalance(); // 变动前可用余额
            BigDecimal after = mutateAvailable(account.getNormalBalanceDirection(), leg.direction(), before, leg.amount()); // 计算变动后余额
            if (after.compareTo(BigDecimal.ZERO) < 0) { // 若变动后为负
                throw new BizException(AccountErrorCode.INSUFFICIENT_BALANCE); // 余额不足，拒绝过账
            }
            boolean updated = balanceRepository.compareAndSet( // 乐观锁 CAS 更新余额
                    tenantId,
                    account.getAccountNo(),
                    balance.getVersion(), // 期望版本号
                    after, // 新可用余额
                    balance.getFrozenBalance(), // 冻结余额不变
                    balance.getInTransitBalance(), // 在途余额不变
                    BigDecimal.ZERO, // 最低可用余额约束为 0
                    accountingDate, // 最后交易日期
                    accountingDate); // 会计日
            if (updated) { // CAS 成功
                AccountEntryEntity entry = new AccountEntryEntity(); // 构造子账分录
                entry.setTenantId(tenantId); // 租户
                entry.setEntryId("AE" + idGenerator.nextStringId()); // 分录 ID
                entry.setTransactionNo(transactionNo); // 关联交易号
                entry.setEntrySeq(entrySeq); // 分录序号
                entry.setAccountNo(account.getAccountNo()); // 账户号
                entry.setCounterpartyAccountNo(leg.counterpartyAccountNo()); // 对手方账户号
                entry.setDirection(leg.direction().name()); // 借贷方向
                entry.setBalanceComponent(BalanceBucket.AVAILABLE.name()); // 余额桶：可用
                entry.setAmount(leg.amount()); // 分录金额
                entry.setBalanceBefore(before); // 变动前余额（审计追溯）
                entry.setBalanceAfter(after); // 变动后余额（审计追溯）
                entry.setAccountingDate(accountingDate); // 会计日
                entry.setPostedAt(now); // 过账时间
                entry.setRuleVersion(RULE_VERSION); // 规则版本
                entry.setCreatedAt(now); // 创建时间
                entry.setUpdatedAt(now); // 更新时间
                entryRepository.save(entry); // 持久化子账分录
                return; // 本腿完成
            }
        }
        throw new BizException(AccountErrorCode.CONCURRENT_UPDATE); // 重试耗尽仍 CAS 失败
    }

    private List<LedgerLine> attachEntryIds(List<LedgerLine> lines, String transactionNo) { // 为总账行附加 account_entry_id
        List<LedgerLine> attached = new ArrayList<>(lines.size()); // 新列表
        int index = 0; // 序号计数
        for (LedgerLine line : lines) { // 遍历总账行
            attached.add(new LedgerLine( // 复制并替换 entryId
                    line.sequence(), // 保持行序号
                    "AE" + transactionNo + "-" + (++index), // 合成 entry 关联 ID（TODO: 应使用真实 entry_id）
                    line.subjectCode(), // 科目
                    line.direction(), // 借贷方向
                    line.amount(), // 金额
                    line.currency())); // 币种
        }
        return attached; // 返回带 ID 的总账行
    }

    private static BigDecimal mutateAvailable(String normalDirection, EntryDirection direction, BigDecimal current, // 余额变动计算
                                              BigDecimal amount) { // 分录金额
        boolean creditNormal = "CREDIT".equals(normalDirection); // 是否为贷方余额账户（负债类）
        boolean increases = creditNormal == (direction == EntryDirection.CREDIT); // 本次分录是否增加余额
        return increases ? current.add(amount) : current.subtract(amount); // 增加则加，减少则减
    }

    private static boolean isDebitDecrease(String normalDirection) { // 借方是否减少余额（辅助方法，当前未使用）
        return "CREDIT".equals(normalDirection); // 贷方正常账户：借方分录减少余额
    }

    private static void ensureActive(AccountEntity account) { // 校验账户可交易
        AccountStatus status = AccountStatus.valueOf(account.getStatus()); // 解析状态枚举
        if (status != AccountStatus.ACTIVE) { // 非 ACTIVE
            throw new BizException(AccountErrorCode.ACCOUNT_STATUS_NOT_ALLOWED); // 账户状态不允许过账
        }
    }

    private static LedgerLine ledgerLine(int sequence, String subject, DebitCreditDirection direction, // 构造总账行
                                         BigDecimal amount, String currency) { // 参数：序号、科目、方向、金额、币种
        return new LedgerLine(sequence, "pending", subject, direction, amount, currency); // entryId 稍后由 attachEntryIds 填充
    }

    private static String digest(WriteContext context, Object... payload) { // 计算请求摘要
        return Integer.toHexString(Objects.hash(context.tenantId(), context.bizNo(), context.bizType(), payload)); // 32 位 hash 十六进制
    }

    private static String voucherNo(String transactionNo) { // 由交易号生成凭证号
        return "V" + transactionNo; // 前缀 V
    }

    private static List<String> voucherNos(String transactionNo) { // 凭证号列表（当前每笔交易一张凭证）
        return List.of(voucherNo(transactionNo)); // 单元素列表
    }

    private static String accountingPeriod(LocalDate accountingDate) { // 会计日转会计期间
        return YearMonth.from(accountingDate).format(DateTimeFormatter.ofPattern("yyyyMM")); // 格式 yyyyMM
    }

    private LocalDateTime currentTime() { // 当前 UTC 本地时间
        return LocalDateTime.ofInstant(accountingClock.now(), ZoneOffset.UTC); // 从会计时钟取 instant 转 LocalDateTime
    }

    private PostingResult toResult(AccountTransactionEntity txn, boolean idempotent, List<String> voucherNos) { // 实体转 API 结果
        BizType bizType = BizType.valueOf(txn.getBizType()); // 业务类型
        TxnStatus status = switch (txn.getStatus()) { // 状态映射
            case "SUCCESS" -> TxnStatus.SUCCEEDED; // 成功
            case "FAILED" -> TxnStatus.FAILED; // 失败
            default -> TxnStatus.PROCESSING; // 其他视为处理中
        };
        boolean retryable = txn.getFailureCode() != null // 是否可重试
                && AccountErrorCode.CONCURRENT_UPDATE.getCode().equals(txn.getFailureCode()); // 仅并发冲突可重试
        return new PostingResult( // 构造返回 DTO
                txn.getRequestId(), // 请求 ID
                txn.getTransactionNo(), // 交易号
                txn.getBizNo(), // 业务单号
                bizType, // 业务类型
                status, // 交易状态
                idempotent, // 是否幂等命中
                voucherNos, // 凭证号列表
                txn.getAccountingDate(), // 会计日
                txn.getFailureCode(), // 失败码
                txn.getFailureSummary(), // 失败摘要
                retryable, // 是否可重试
                Instant.now()); // 响应时间戳
    }

    @FunctionalInterface // 函数式接口：延迟提供过账计划
    private interface PostingPlanSupplier { // 过账计划供应器
        PostingPlan get(); // 获取计划
    }

    private record PostingPlan(List<PostingLeg> legs, List<LedgerLine> ledgerLines) { // 过账计划：子账腿 + 总账行
    }

    private record PostingLeg(AccountEntity account, EntryDirection direction, BigDecimal amount, // 子账分录腿
                              String counterpartyAccountNo) { // 对手方账号
    }
}
