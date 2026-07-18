package com.payment.account.core.service; // 声明当前类所属包为核心服务包

import com.payment.account.api.dto.AccountDTO; // 引入账户信息 DTO
import com.payment.account.api.dto.AccountEntryDTO; // 引入业务账流水 DTO
import com.payment.account.api.dto.BalanceDTO; // 引入余额信息 DTO
import com.payment.account.common.enums.AccountType; // 引入账户类型枚举
import com.payment.account.common.enums.OwnerType; // 引入主体类型枚举
import com.payment.account.common.exception.AccountErrorCode; // 引入账户业务错误码
import com.payment.account.common.exception.BizException; // 引入业务异常类
import com.payment.account.domain.entity.AccountEntity; // 引入账户实体
import com.payment.account.domain.entity.AccountEntryEntity; // 引入业务账流水实体
import com.payment.account.domain.repository.AccountBalanceRepository; // 引入余额仓储接口
import com.payment.account.domain.repository.AccountEntryRepository; // 引入业务账流水仓储接口
import com.payment.account.domain.repository.AccountRepository; // 引入账户仓储接口
import org.springframework.stereotype.Service; // 引入 Spring 服务注解

import java.util.List; // 引入列表接口

/**
 * 账户查询服务。
 */
@Service // 注册为 Spring 业务服务
public class AccountQueryService { // 账户与余额、流水查询服务

    private final AccountRepository accountRepository; // 逻辑账户数据访问仓储
    private final AccountBalanceRepository balanceRepository; // 账户余额数据访问仓储
    private final AccountEntryRepository entryRepository; // 业务账流水数据访问仓储

    public AccountQueryService(AccountRepository accountRepository, // 构造注入查询所需依赖
                               AccountBalanceRepository balanceRepository, // 余额仓储
                               AccountEntryRepository entryRepository) { // 流水仓储
        this.accountRepository = accountRepository; // 保存账户仓储引用
        this.balanceRepository = balanceRepository; // 保存余额仓储引用
        this.entryRepository = entryRepository; // 保存流水仓储引用
    }

    public List<AccountDTO> listAccounts(OwnerType ownerType, Long ownerId) { // 查询指定主体下全部逻辑账户
        return accountRepository.listByOwner(ownerType.getCode(), ownerId).stream() // 按主体类型与 ID 查询账户列表
                .map(this::toDto) // 将每个账户实体映射为 DTO
                .toList(); // 收集为不可变列表并返回
    }

    public BalanceDTO getBalance(String accountNo) { // 按账户号查询余额详情
        var balance = balanceRepository.findByAccountNo(accountNo) // 查询余额记录
                .orElseThrow(() -> new BizException(AccountErrorCode.ACCOUNT_NOT_FOUND, accountNo)); // 不存在则抛账户不存在异常
        AccountEntity account = accountRepository.findByAccountNo(accountNo) // 查询账户基本信息以获取币种
                .orElseThrow(() -> new BizException(AccountErrorCode.ACCOUNT_NOT_FOUND, accountNo)); // 不存在则抛账户不存在异常

        BalanceDTO dto = new BalanceDTO(); // 创建余额 DTO
        dto.setAccountNo(accountNo); // 设置账户号
        dto.setAvailable(balance.available); // 设置可用余额
        dto.setFrozen(balance.frozen); // 设置冻结余额
        dto.setInTransit(balance.inTransit); // 设置在途余额
        dto.setCurrency(account.currency); // 设置币种
        return dto; // 返回余额 DTO
    }

    public List<AccountEntryDTO> listEntries(String accountNo, int limit) { // 按账户号分页查询业务账流水
        return entryRepository.listByAccountNo(accountNo, limit).stream() // 从仓储查询限定条数的流水
                .map(this::toEntryDto) // 将每条流水实体映射为 DTO
                .toList(); // 收集为不可变列表并返回
    }

    private AccountDTO toDto(AccountEntity entity) { // 将账户实体转换为 DTO
        AccountDTO dto = new AccountDTO(); // 创建账户 DTO
        dto.setAccountNo(entity.accountNo); // 设置账户号
        dto.setOwnerId(entity.ownerId); // 设置主体 ID
        dto.setOwnerType(OwnerType.fromCode(entity.ownerType)); // 设置主体类型枚举
        dto.setAccountType(AccountType.fromCode(entity.accountType)); // 设置账户类型枚举
        dto.setCurrency(entity.currency); // 设置币种
        dto.setStatus(entity.status); // 设置账户状态
        return dto; // 返回账户 DTO
    }

    private AccountEntryDTO toEntryDto(AccountEntryEntity entity) { // 将业务账流水实体转换为 DTO
        AccountEntryDTO dto = new AccountEntryDTO(); // 创建流水 DTO
        dto.setEntryNo(entity.entryNo); // 设置流水号
        dto.setTxnNo(entity.txnNo); // 设置关联账务事务号
        dto.setAccountNo(entity.accountNo); // 设置账户号
        dto.setDirection(entity.direction); // 设置流水方向
        dto.setAmount(entity.amount); // 设置流水金额
        dto.setBeforeAvail(entity.beforeAvail); // 设置变动前可用余额
        dto.setAfterAvail(entity.afterAvail); // 设置变动后可用余额
        dto.setCreateTime(entity.createTime); // 设置创建时间
        return dto; // 返回流水 DTO
    }
}
