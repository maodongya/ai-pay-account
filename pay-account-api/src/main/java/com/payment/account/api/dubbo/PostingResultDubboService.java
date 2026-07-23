package com.payment.account.api.dubbo;

import com.payment.account.api.service.PostingResultService;

/**
 * Dubbo unknown-result recovery contract, queried by idempotency key or transaction number.
 */
public interface PostingResultDubboService extends PostingResultService {
}
