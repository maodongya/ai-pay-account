package com.payment.account.api.dubbo; // Dubbo 过账结果查询 RPC 契约所在包

import com.payment.account.api.service.PostingResultService; // 过账结果查询应用服务接口

/**
 * Dubbo unknown-result recovery contract, queried by idempotency key or transaction number. // Dubbo 未知结果恢复契约，按幂等键或交易号查询
 */
public interface PostingResultDubboService extends PostingResultService { // Dubbo 过账结果查询服务
}
