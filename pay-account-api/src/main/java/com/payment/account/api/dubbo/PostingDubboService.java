package com.payment.account.api.dubbo;

import com.payment.account.api.service.PostingService;

/**
 * Dubbo write contract. Consumers must disable transport-level retries for fund writes.
 */
public interface PostingDubboService extends PostingService {
}
