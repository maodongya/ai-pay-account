package com.payment.account.api.result; // API 结果对象所在包

import com.payment.account.api.dto.ApiDtos.AccountDto; // 账户 DTO
import com.payment.account.common.enums.BizType; // 业务类型枚举
import com.payment.account.common.enums.TxnStatus; // 交易状态枚举

import java.io.Serializable; // 序列化标记接口
import java.math.BigDecimal; // 高精度金额
import java.time.Instant; // 时间点
import java.time.LocalDate; // 会计日期
import java.util.List; // 列表接口

public final class ApiResults { // 对外 API 结果 DTO 容器
    private ApiResults() { // 私有构造：禁止实例化
    }

    public record OpenAccountResult( // 开户结果
            String requestId, // 请求 ID
            String accountNo, // 新开账号
            AccountDto account, // 账户详情
            boolean idempotent // 是否幂等命中（重复请求）
    ) implements Serializable { // 可序列化 DTO
    }

    public record PostingResult( // 过账结果
            String requestId, // 请求 ID
            String transactionNo, // 交易号
            String bizNo, // 业务单号
            BizType bizType, // 业务类型
            TxnStatus status, // 交易状态
            boolean idempotent, // 是否幂等命中
            List<String> voucherNos, // 生成的总账凭证号列表
            LocalDate accountingDate, // 会计日期
            String errorCode, // 错误码（失败时）
            String errorMessage, // 错误消息（失败时）
            boolean retryable, // 是否建议重试
            Instant processedAt // 处理完成时间
    ) implements Serializable { // 可序列化 DTO
        public PostingResult { // 紧凑构造器：规范化 voucherNos
            voucherNos = voucherNos == null ? List.of() : List.copyOf(voucherNos); // 空则空列表，否则不可变拷贝
        }
    }

    public record PageResult<T extends Serializable>( // 游标分页结果
            List<T> items, // 当前页数据
            String nextCursor, // 下一页游标
            boolean hasMore, // 是否还有更多
            Instant dataAt // 数据快照时间
    ) implements Serializable { // 可序列化 DTO
        public PageResult { // 紧凑构造器：规范化 items
            items = items == null ? List.of() : List.copyOf(items); // 空则空列表，否则不可变拷贝
        }
    }

    public record TrialBalanceResult( // 试算平衡结果
            LocalDate accountingDate, // 会计日期
            String currency, // 币种
            BigDecimal debitTotal, // 借方合计
            BigDecimal creditTotal, // 贷方合计
            boolean balanced, // 借贷是否平衡
            Instant calculatedAt // 计算时间
    ) implements Serializable { // 可序列化 DTO
    }
}
