package com.payment.account.core.service.impl; // 过账结果查询服务包

import com.payment.account.api.query.LedgerQueries.PostingByIdempotencyKeyQuery; // 按幂等键查询
import com.payment.account.api.query.LedgerQueries.PostingByTransactionNoQuery; // 按交易号查询
import com.payment.account.api.result.ApiResults.PostingResult; // 过账结果 DTO
import com.payment.account.api.service.PostingResultService; // 结果查询接口
import com.payment.account.common.enums.BizType; // 业务类型
import com.payment.account.common.enums.TxnStatus; // 交易状态
import com.payment.account.common.exception.AccountErrorCode; // 错误码
import com.payment.account.common.exception.BizException; // 业务异常
import com.payment.account.domain.entity.AccountTransactionEntity; // 交易实体
import com.payment.account.domain.repository.AccountTransactionRepository; // 交易仓储
import java.time.Instant; // 时间戳
import java.util.List; // 列表
import org.springframework.stereotype.Service; // Spring 服务

@Service // 注册为 Spring Bean
public class PostingResultServiceImpl implements PostingResultService { // 过账结果查询实现
    private final AccountTransactionRepository transactionRepository; // 交易头仓储

    public PostingResultServiceImpl(AccountTransactionRepository transactionRepository) { // 构造注入
        this.transactionRepository = transactionRepository; // 保存仓储引用
    }

    @Override
    public PostingResult getByIdempotencyKey(PostingByIdempotencyKeyQuery query) { // 按幂等键查过账结果
        AccountTransactionEntity txn = transactionRepository.findByBusinessKey( // 查 tenant+bizNo+bizType
                        query.tenantId(), query.bizNo(), query.bizType().name())
                .orElseThrow(() -> new BizException(AccountErrorCode.TRANSACTION_NOT_FOUND)); // 不存在则报错
        return toResult(txn); // 转 DTO 返回
    }

    @Override
    public PostingResult getByTransactionNo(PostingByTransactionNoQuery query) { // 按交易号查过账结果
        AccountTransactionEntity txn = transactionRepository.findByTransactionNo(query.tenantId(), query.transactionNo()) // 查交易
                .orElseThrow(() -> new BizException(AccountErrorCode.TRANSACTION_NOT_FOUND)); // 不存在则报错
        return toResult(txn); // 转 DTO 返回
    }

    private PostingResult toResult(AccountTransactionEntity txn) { // 交易实体转过账结果 DTO
        TxnStatus status = switch (txn.getStatus()) { // 数据库状态映射 API 状态
            case "SUCCESS" -> TxnStatus.SUCCEEDED; // 成功
            case "FAILED" -> TxnStatus.FAILED; // 失败
            default -> TxnStatus.PROCESSING; // INIT 等视为处理中
        };
        return new PostingResult( // 组装结果
                txn.getRequestId(), // 请求 ID
                txn.getTransactionNo(), // 交易号
                txn.getBizNo(), // 业务单号
                BizType.valueOf(txn.getBizType()), // 业务类型
                status, // 状态
                true, // 查询路径均视为已存在记录（非首次写入）
                List.of("V" + txn.getTransactionNo()), // 凭证号列表
                txn.getAccountingDate(), // 会计日
                txn.getFailureCode(), // 失败码
                txn.getFailureSummary(), // 失败摘要
                false, // 查询接口不判断可重试
                Instant.now()); // 响应时间
    }
}
