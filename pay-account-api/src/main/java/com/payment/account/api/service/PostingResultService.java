package com.payment.account.api.service; // 过账结果查询服务接口所在包

import com.payment.account.api.query.LedgerQueries.PostingByIdempotencyKeyQuery; // 按幂等键查询
import com.payment.account.api.query.LedgerQueries.PostingByTransactionNoQuery; // 按交易号查询
import com.payment.account.api.result.ApiResults.PostingResult; // 过账结果 DTO

public interface PostingResultService { // 过账结果查询应用服务（未知结果恢复）
    PostingResult getByIdempotencyKey(PostingByIdempotencyKeyQuery query); // 按幂等键查询过账结果

    PostingResult getByTransactionNo(PostingByTransactionNoQuery query); // 按交易号查询过账结果
}
