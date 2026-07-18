package com.payment.account.core.service; // 声明当前类所属包为核心服务包

import com.payment.account.api.dto.AccountDTO; // 引入账户信息 DTO
import com.payment.account.api.dto.OpenAccountRequest; // 引入开户请求 DTO
import com.payment.account.api.dto.OpenAccountResult; // 引入开户结果 DTO
import com.payment.account.common.enums.AccountType; // 引入账户类型枚举
import com.payment.account.common.enums.OwnerStatus; // 引入主体状态枚举
import com.payment.account.common.enums.OwnerType; // 引入主体类型枚举
import com.payment.account.common.util.MoneyUtils; // 引入金额处理工具
import com.payment.account.core.support.AccountResolver; // 引入账户号解析器
import com.payment.account.core.template.DefaultAccountTemplate; // 引入默认开户模板
import com.payment.account.domain.entity.AccountBalanceEntity; // 引入账户余额实体
import com.payment.account.domain.entity.AccountEntity; // 引入账户实体
import com.payment.account.domain.entity.AccountOwnerEntity; // 引入账户主体实体
import com.payment.account.domain.repository.AccountBalanceRepository; // 引入余额仓储接口
import com.payment.account.domain.repository.AccountOwnerRepository; // 引入主体仓储接口
import com.payment.account.domain.repository.AccountRepository; // 引入账户仓储接口
import org.springframework.stereotype.Service; // 引入 Spring 服务注解
import org.springframework.transaction.annotation.Transactional; // 引入声明式事务注解

import java.math.BigDecimal; // 引入高精度金额类型
import java.util.ArrayList; // 引入可变列表实现
import java.util.List; // 引入列表接口

/**
 * 开户服务：创建主体、逻辑账户与零余额。
 */
@Service // 注册为 Spring 业务服务
public class AccountOpenService { // 账户开户服务，负责主体与逻辑账户初始化

    private static final String DEFAULT_CURRENCY = "CNY"; // 默认币种为人民币

    private final AccountOwnerRepository ownerRepository; // 账户主体数据访问仓储
    private final AccountRepository accountRepository; // 逻辑账户数据访问仓储
    private final AccountBalanceRepository balanceRepository; // 账户余额数据访问仓储
    private final AccountResolver accountResolver; // 账户号生成与解析器

    public AccountOpenService(AccountOwnerRepository ownerRepository, // 构造注入开户所需依赖
                              AccountRepository accountRepository, // 账户仓储
                              AccountBalanceRepository balanceRepository, // 余额仓储
                              AccountResolver accountResolver) { // 账户解析器
        this.ownerRepository = ownerRepository; // 保存主体仓储引用
        this.accountRepository = accountRepository; // 保存账户仓储引用
        this.balanceRepository = balanceRepository; // 保存余额仓储引用
        this.accountResolver = accountResolver; // 保存账户解析器引用
    }

    @Transactional(rollbackFor = Exception.class) // 开户流程在同一事务中提交
    public OpenAccountResult openAccount(OpenAccountRequest request) { // 按请求为主体开通默认逻辑账户
        OwnerType ownerType = request.getOwnerType(); // 读取主体类型
        Long ownerId = request.getOwnerId(); // 读取主体 ID

        ensureOwner(ownerId, ownerType, request.getOwnerName()); // 确保主体记录存在且状态正常

        List<AccountDTO> opened = new ArrayList<>(); // 收集本次新开通的账户列表
        for (AccountType accountType : DefaultAccountTemplate.accountTypesFor(ownerType)) { // 遍历该主体类型默认账户模板
            if (accountRepository.findByOwnerAndType(ownerType.getCode(), ownerId, // 查询该逻辑账户是否已存在
                    accountType.getCode(), DEFAULT_CURRENCY).isPresent()) { // 按主体、账户类型与币种定位
                continue; // 已存在则跳过，保证幂等
            }
            String accountNo = accountResolver.generateAccountNo(ownerType, ownerId, accountType); // 生成新账户号
            AccountEntity account = new AccountEntity(); // 创建逻辑账户实体
            account.accountNo = accountNo; // 设置账户号
            account.ownerId = ownerId; // 设置所属主体 ID
            account.ownerType = ownerType.getCode(); // 设置主体类型编码
            account.accountType = accountType.getCode(); // 设置账户类型编码
            account.currency = DEFAULT_CURRENCY; // 设置币种
            account.status = OwnerStatus.NORMAL.getCode(); // 设置账户状态为正常
            accountRepository.save(account); // 持久化逻辑账户

            AccountBalanceEntity balance = new AccountBalanceEntity(); // 创建零余额记录
            balance.accountNo = accountNo; // 关联账户号
            balance.available = MoneyUtils.normalize(BigDecimal.ZERO); // 可用余额初始为零
            balance.frozen = MoneyUtils.normalize(BigDecimal.ZERO); // 冻结余额初始为零
            balance.inTransit = MoneyUtils.normalize(BigDecimal.ZERO); // 在途余额初始为零
            balance.version = 0; // 乐观锁版本号初始为零
            balanceRepository.save(balance); // 持久化余额记录

            opened.add(toDto(account)); // 将新开通账户转为 DTO 加入结果列表
        }

        if (opened.isEmpty()) { // 若本次未新开通任何账户（全部已存在）
            accountRepository.listByOwner(ownerType.getCode(), ownerId).forEach(a -> opened.add(toDto(a))); // 返回该主体下已有全部账户
        }

        OpenAccountResult result = new OpenAccountResult(); // 创建开户结果对象
        result.setOwnerId(ownerId); // 设置主体 ID
        result.setAccounts(opened); // 设置账户列表
        return result; // 返回开户结果
    }

    private void ensureOwner(Long ownerId, OwnerType ownerType, String ownerName) { // 确保账户主体记录存在
        AccountOwnerEntity owner = ownerRepository.findByOwner(ownerId, ownerType.getCode()) // 按主体 ID 与类型查询
                .orElseGet(AccountOwnerEntity::new); // 不存在则创建新实体
        owner.ownerId = ownerId; // 设置主体 ID
        owner.ownerType = ownerType.getCode(); // 设置主体类型编码
        owner.ownerName = ownerName; // 设置主体名称
        owner.status = OwnerStatus.NORMAL.getCode(); // 设置主体状态为正常
        ownerRepository.save(owner); // 持久化主体记录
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
}
