package com.payment.account.api.service;

import com.payment.account.api.query.LedgerQueries.PostingByIdempotencyKeyQuery;
import com.payment.account.api.query.LedgerQueries.PostingByTransactionNoQuery;
import com.payment.account.api.result.ApiResults.PostingResult;

public interface PostingResultService {
    PostingResult getByIdempotencyKey(PostingByIdempotencyKeyQuery query);

    PostingResult getByTransactionNo(PostingByTransactionNoQuery query);
}
