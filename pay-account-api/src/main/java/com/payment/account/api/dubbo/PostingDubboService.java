package com.payment.account.api.dubbo; // Dubbo 过账写 RPC 契约所在包

import com.payment.account.api.service.PostingService; // 过账写应用服务接口

/**
 * Dubbo write contract. Consumers must disable transport-level retries for fund writes. // Dubbo 写契约；资金写操作须关闭传输层重试
 */
public interface PostingDubboService extends PostingService { // Dubbo 过账写服务
}
