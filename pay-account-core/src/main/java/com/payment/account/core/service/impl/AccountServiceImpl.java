package com.payment.account.core.service.impl; // 账户服务实现所在包

import com.payment.account.api.command.AccountCommands.OpenAccountCommand; // 开户命令 DTO
import com.payment.account.api.dto.ApiDtos.AccountDto; // 账户信息 DTO
import com.payment.account.api.query.AccountQueries.AccountsByOwnerQuery; // 按主体查询账户请求
import com.payment.account.api.result.ApiResults.OpenAccountResult; // 开户结果 DTO
import com.payment.account.api.service.AccountService; // 账户服务接口
import com.payment.account.common.enums.AccountStatus; // 账户状态枚举
import com.payment.account.common.enums.AccountType; // 账户类型枚举
import com.payment.account.common.enums.BizType; // 业务类型枚举
import com.payment.account.common.enums.OwnerType; // 主体类型枚举
import com.payment.account.common.exception.AccountErrorCode; // 账务错误码
import com.payment.account.common.exception.BizException; // 业务异常
import com.payment.account.common.id.AccountNoGenerator; // 账户号生成器
import com.payment.account.common.id.IdGenerator; // 分布式 ID 生成器
import com.payment.account.common.money.MoneyUtils; // 金额与币种工具
import com.payment.account.core.time.AccountingClock; // 会计时钟
import com.payment.account.domain.entity.AccountBalanceEntity; // 余额快照实体
import com.payment.account.domain.entity.AccountEntity; // 账户实体
import com.payment.account.domain.entity.AccountOwnerEntity; // 账户主体实体
import com.payment.account.domain.entity.AccountTransactionEntity; // 交易头实体
import com.payment.account.domain.repository.AccountBalanceRepository; // 余额仓储
import com.payment.account.domain.repository.AccountOwnerRepository; // 主体仓储
import com.payment.account.domain.repository.AccountRepository; // 账户仓储
import com.payment.account.domain.repository.AccountTransactionRepository; // 交易仓储
import java.math.BigDecimal; // 金额精度类型
import java.time.Instant; // 时间点（本类未直接使用，保留 import）
import java.time.LocalDateTime; // 本地日期时间
import java.time.ZoneOffset; // UTC 时区偏移
import java.util.List; // 列表类型
import java.util.Objects; // 对象工具
import java.util.Optional; // 可选值容器
import org.springframework.stereotype.Service; // Spring 服务注解
import org.springframework.transaction.annotation.Transactional; // 声明式事务

@Service // 注册为 Spring 服务 Bean
public class AccountServiceImpl implements AccountService { // 账户开户与查询服务实现
    private static final String LEDGER_CELL = "CELL_DEFAULT"; // 默认账簿单元标识

    private final AccountOwnerRepository ownerRepository; // 账户主体仓储
    private final AccountRepository accountRepository; // 账户仓储
    private final AccountBalanceRepository balanceRepository; // 余额仓储
    private final AccountTransactionRepository transactionRepository; // 交易仓储
    private final AccountNoGenerator accountNoGenerator; // 账户号生成器
    private final IdGenerator idGenerator; // ID 生成器
    private final AccountingClock accountingClock; // 会计时钟

    public AccountServiceImpl(AccountOwnerRepository ownerRepository, // 构造器注入各依赖
                              AccountRepository accountRepository,
                              AccountBalanceRepository balanceRepository,
                              AccountTransactionRepository transactionRepository,
                              AccountNoGenerator accountNoGenerator,
                              IdGenerator idGenerator,
                              AccountingClock accountingClock) {
        this.ownerRepository = ownerRepository; // 保存主体仓储
        this.accountRepository = accountRepository; // 保存账户仓储
        this.balanceRepository = balanceRepository; // 保存余额仓储
        this.transactionRepository = transactionRepository; // 保存交易仓储
        this.accountNoGenerator = accountNoGenerator; // 保存账户号生成器
        this.idGenerator = idGenerator; // 保存 ID 生成器
        this.accountingClock = accountingClock; // 保存会计时钟
    }

    @Override // 实现接口方法
    @Transactional(rollbackFor = Exception.class) // 异常时回滚事务
    public OpenAccountResult openAccount(OpenAccountCommand command) { // 开户（支持幂等与重复开户）
        String currency = MoneyUtils.normalizeCurrency(command.currency()); // 规范化币种代码
        String digest = Integer.toHexString(Objects.hash( // 计算请求摘要用于幂等校验
                command.ownerType(), command.ownerId(), command.accountType(), currency,
                command.businessDimension(), command.subAccountDimension()));
        Optional<AccountTransactionEntity> existingTxn = transactionRepository.findByBusinessKey( // 按业务键查已有交易
                command.context().tenantId(), command.context().bizNo(), BizType.ACCOUNT_OPEN.name());
        if (existingTxn.isPresent()) { // 幂等：同一 bizNo 已处理过
            if (!Objects.equals(existingTxn.get().getRequestDigest(), digest)) { // 摘要不一致说明参数冲突
                throw new BizException(AccountErrorCode.IDEMPOTENCY_CONFLICT); // 抛出幂等冲突异常
            }
            AccountEntity account = findOpenedAccount(command, currency) // 查找已开账户
                    .orElseThrow(() -> new BizException(AccountErrorCode.ACCOUNT_NOT_FOUND)); // 找不到则报错
            return new OpenAccountResult(command.context().requestId(), account.getAccountNo(), toDto(account), true); // 返回幂等结果
        }

        ensureOwner(command); // 确保主体记录存在
        List<AccountEntity> existing = accountRepository.findByOwner( // 查同主体同类型同币种是否已有账户
                command.context().tenantId(),
                command.ownerType().name(),
                command.ownerId(),
                command.accountType().name(),
                currency);
        if (!existing.isEmpty()) { // 账户已存在（非幂等路径下的重复开户）
            AccountEntity account = existing.get(0); // 取第一个已有账户
            recordOpenTransaction(command, digest, account.getAccountNo()); // 补记开户交易流水
            return new OpenAccountResult(command.context().requestId(), account.getAccountNo(), toDto(account), true); // 返回已有账户
        }

        LocalDateTime now = LocalDateTime.ofInstant(accountingClock.now(), ZoneOffset.UTC); // 当前 UTC 本地时间
        AccountEntity account = new AccountEntity(); // 新建账户实体
        account.setTenantId(command.context().tenantId()); // 设置租户 ID
        account.setAccountId("ACC" + idGenerator.nextStringId()); // 生成内部账户 ID
        account.setAccountNo(accountNoGenerator.next(command.ownerType(), command.accountType())); // 生成对外账户号
        account.setOwnerId(command.ownerId()); // 设置主体 ID
        account.setOwnerType(command.ownerType().name()); // 设置主体类型
        account.setAccountType(command.accountType().name()); // 设置账户类型
        account.setBusinessDimension(command.businessDimension()); // 设置业务维度
        account.setCurrency(currency); // 设置币种
        account.setLedgerCellId(LEDGER_CELL); // 设置账簿单元
        account.setNormalBalanceDirection(normalDirection(command.accountType())); // 设置正常余额方向
        account.setStatus(AccountStatus.ACTIVE.name()); // 设置为活跃状态
        account.setOpenedAt(now); // 设置开户时间
        account.setCreatedAt(now); // 设置创建时间
        account.setUpdatedAt(now); // 设置更新时间
        accountRepository.save(account); // 持久化账户

        AccountBalanceEntity balance = new AccountBalanceEntity(); // 新建余额快照
        balance.setTenantId(command.context().tenantId()); // 设置租户 ID
        balance.setAccountNo(account.getAccountNo()); // 关联账户号
        balance.setAvailableBalance(BigDecimal.ZERO); // 可用余额初始为 0
        balance.setFrozenBalance(BigDecimal.ZERO); // 冻结余额初始为 0
        balance.setInTransitBalance(BigDecimal.ZERO); // 在途余额初始为 0
        balance.setPreviousDayBalance(BigDecimal.ZERO); // 上日余额初始为 0
        balance.setAccountingDate(accountingClock.accountingDate()); // 设置会计日
        balance.setVersion(0L); // 乐观锁版本初始为 0
        balance.setCreatedAt(now); // 设置创建时间
        balance.setUpdatedAt(now); // 设置更新时间
        balanceRepository.save(balance); // 持久化余额

        recordOpenTransaction(command, digest, account.getAccountNo()); // 记录开户交易
        return new OpenAccountResult(command.context().requestId(), account.getAccountNo(), toDto(account), false); // 返回新开户结果
    }

    @Override // 实现接口方法
    public List<AccountDto> listAccounts(AccountsByOwnerQuery query) { // 按主体查询账户列表
        return accountRepository.findByOwner( // 从仓储查询
                        query.tenantId(),
                        query.ownerType().name(),
                        query.ownerId(),
                        query.accountType() == null ? null : query.accountType().name(), // 账户类型可选
                        query.currency())
                .stream() // 转为流
                .map(this::toDto) // 映射为 DTO
                .toList(); // 收集为不可变列表
    }

    private void ensureOwner(OpenAccountCommand command) { // 确保账户主体存在，不存在则创建
        if (ownerRepository.findByOwnerKey( // 按租户+主体类型+主体 ID 查找
                command.context().tenantId(), command.ownerType().name(), command.ownerId()).isPresent()) {
            return; // 已存在则直接返回
        }
        LocalDateTime now = LocalDateTime.ofInstant(accountingClock.now(), ZoneOffset.UTC); // 当前 UTC 本地时间
        AccountOwnerEntity owner = new AccountOwnerEntity(); // 新建主体实体
        owner.setTenantId(command.context().tenantId()); // 设置租户 ID
        owner.setOwnerId(command.ownerId()); // 设置主体 ID
        owner.setOwnerType(command.ownerType().name()); // 设置主体类型
        owner.setStatus(AccountStatus.ACTIVE.name()); // 设置为活跃
        owner.setDataVersion(0L); // 数据版本初始为 0
        owner.setCreatedAt(now); // 设置创建时间
        owner.setUpdatedAt(now); // 设置更新时间
        ownerRepository.save(owner); // 持久化主体
    }

    private Optional<AccountEntity> findOpenedAccount(OpenAccountCommand command, String currency) { // 查找已开账户
        List<AccountEntity> accounts = accountRepository.findByOwner( // 按主体与账户类型查询
                command.context().tenantId(),
                command.ownerType().name(),
                command.ownerId(),
                command.accountType().name(),
                currency);
        return accounts.stream().findFirst(); // 返回第一个（若存在）
    }

    private void recordOpenTransaction(OpenAccountCommand command, String digest, String accountNo) { // 记录开户交易流水
        if (transactionRepository.findByBusinessKey( // 再次检查是否已记录（防并发重复）
                command.context().tenantId(), command.context().bizNo(), BizType.ACCOUNT_OPEN.name()).isPresent()) {
            return; // 已存在则跳过
        }
        LocalDateTime now = LocalDateTime.ofInstant(accountingClock.now(), ZoneOffset.UTC); // 当前 UTC 本地时间
        AccountTransactionEntity txn = new AccountTransactionEntity(); // 新建交易实体
        txn.setTenantId(command.context().tenantId()); // 设置租户 ID
        txn.setTransactionNo("TX" + idGenerator.nextStringId()); // 生成交易号
        txn.setRequestId(command.context().requestId()); // 设置请求 ID
        txn.setBizNo(command.context().bizNo()); // 设置业务单号
        txn.setBizType(BizType.ACCOUNT_OPEN.name()); // 业务类型为开户
        txn.setEventType("OPEN_ACCOUNT"); // 事件类型
        txn.setRequestDigest(digest + ":" + accountNo); // 请求摘要含账户号
        txn.setLedgerCellId(LEDGER_CELL); // 账簿单元
        txn.setOccurredAt(LocalDateTime.ofInstant(command.context().occurredAt(), ZoneOffset.UTC)); // 业务发生时间
        txn.setReceivedAt(now); // 系统接收时间
        txn.setAccountingDate(accountingClock.accountingDate()); // 会计日
        txn.setStatus("SUCCESS"); // 交易状态成功
        txn.setCreatedAt(now); // 创建时间
        txn.setUpdatedAt(now); // 更新时间
        transactionRepository.save(txn); // 持久化交易
    }

    private static String normalDirection(AccountType accountType) { // 根据账户类型确定正常余额方向
        return switch (accountType) { // 模式匹配
            case PLATFORM_RESERVE, PLATFORM_FEE_INCOME, PLATFORM_MARKETING -> "DEBIT"; // 平台类资产账户借方余额
            default -> "CREDIT"; // 其余默认贷方余额
        };
    }

    private AccountDto toDto(AccountEntity account) { // 账户实体转 API DTO
        return new AccountDto(
                account.getTenantId(), // 租户 ID
                account.getAccountNo(), // 账户号
                OwnerType.valueOf(account.getOwnerType()), // 主体类型枚举
                account.getOwnerId(), // 主体 ID
                AccountType.valueOf(account.getAccountType()), // 账户类型枚举
                account.getCurrency(), // 币种
                AccountStatus.valueOf(account.getStatus()), // 账户状态枚举
                account.getOpenedAt().toInstant(ZoneOffset.UTC)); // 开户时刻转 Instant
    }
}
