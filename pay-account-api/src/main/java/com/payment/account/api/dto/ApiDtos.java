package com.payment.account.api.dto; // API 数据传输对象所在包

import com.payment.account.common.enums.AccountStatus; // 账户状态枚举
import com.payment.account.common.enums.AccountType; // 账户类型枚举
import com.payment.account.common.enums.BalanceBucket; // 余额桶枚举
import com.payment.account.common.enums.BizType; // 业务类型枚举
import com.payment.account.common.enums.EntryDirection; // 分录方向枚举
import com.payment.account.common.enums.OwnerType; // 主体类型枚举

import java.io.Serializable; // 序列化标记接口
import java.math.BigDecimal; // 高精度金额
import java.time.Instant; // 时间点
import java.time.LocalDate; // 会计日期
import java.util.List; // 列表接口

public final class ApiDtos { // 对外 API DTO 容器
    private ApiDtos() { // 私有构造：禁止实例化
    }

    public record AccountDto( // 账户信息 DTO
            String tenantId, // 租户 ID
            String accountNo, // 账号
            OwnerType ownerType, // 主体类型
            String ownerId, // 主体 ID
            AccountType accountType, // 逻辑账户类型
            String currency, // 币种
            AccountStatus status, // 账户状态
            Instant openedAt // 开户时间
    ) implements Serializable { // 可序列化 DTO
    }

    public record BalanceDto( // 账户余额 DTO
            String accountNo, // 账号
            String currency, // 币种
            BigDecimal total, // 总余额
            BigDecimal available, // 可用余额
            BigDecimal frozen, // 冻结余额
            BigDecimal inTransit, // 在途余额
            long version, // 乐观锁版本号
            LocalDate accountingDate, // 会计日期
            Instant dataAt, // 数据快照时间
            String consistency // 读一致性说明（STRONG/EVENTUAL）
    ) implements Serializable { // 可序列化 DTO
    }

    public record AccountEntryDto( // 子账流水 DTO
            String entryNo, // 分录号
            String transactionNo, // 关联交易号
            String voucherNo, // 关联总账凭证号
            String accountNo, // 账号
            String bizNo, // 业务单号
            BizType bizType, // 业务类型
            EntryDirection direction, // 借贷方向
            BalanceBucket balanceBucket, // 余额桶
            BigDecimal amount, // 变动金额
            String currency, // 币种
            BigDecimal beforeBalance, // 变动前余额
            BigDecimal afterBalance, // 变动后余额
            String counterpartyAccountNo, // 对手方账号
            String summary, // 摘要
            LocalDate accountingDate, // 会计日期
            Instant createdAt // 创建时间
    ) implements Serializable { // 可序列化 DTO
    }

    public record LedgerEntryDto( // 总账分录行 DTO
            String entryNo, // 分录号
            int sequence, // 凭证内序号
            String accountNo, // 子账账号（若有）
            String subjectCode, // 会计科目代码
            EntryDirection direction, // 借贷方向
            BigDecimal amount, // 金额
            String currency, // 币种
            BalanceBucket balanceBucket, // 余额桶
            String summary // 摘要
    ) implements Serializable { // 可序列化 DTO
    }

    public record VoucherDto( // 总账凭证 DTO
            String voucherNo, // 凭证号
            String transactionNo, // 关联交易号
            String requestId, // 请求 ID
            String bizNo, // 业务单号
            BizType bizType, // 业务类型
            String eventType, // 事件类型
            LocalDate accountingDate, // 会计日期
            String status, // 凭证状态
            String originalVoucherNo, // 原凭证号（冲正时）
            String ruleVersion, // 记账规则版本
            List<LedgerEntryDto> entries, // 分录行列表
            Instant postedAt // 过账时间
    ) implements Serializable { // 可序列化 DTO
        public VoucherDto { // 紧凑构造器：规范化 entries
            entries = entries == null ? List.of() : List.copyOf(entries); // 空则空列表，否则不可变拷贝
        }
    }
}
