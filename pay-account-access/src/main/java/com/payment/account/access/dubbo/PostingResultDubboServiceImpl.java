package com.payment.account.access.dubbo; // Dubbo 接入层：过账结果查询

import com.payment.account.api.dubbo.PostingResultDubboService; // 过账结果 Dubbo 接口
import com.payment.account.api.dubbo.RpcContractConstants; // RPC 分组与版本常量
import com.payment.account.api.query.LedgerQueries.PostingByIdempotencyKeyQuery; // 幂等键查询条件
import com.payment.account.api.query.LedgerQueries.PostingByTransactionNoQuery; // 交易号查询条件
import com.payment.account.api.result.ApiResults.PostingResult; // 过账结果 DTO
import com.payment.account.core.service.impl.PostingResultServiceImpl; // 核心层结果查询实现（注入具体类避免循环代理）
import org.apache.dubbo.config.annotation.DubboService; // Dubbo 服务暴露注解

@DubboService(group = RpcContractConstants.QUERY_GROUP, version = RpcContractConstants.VERSION, retries = 0) // 查询组、版本 1.0.0、不重试
public class PostingResultDubboServiceImpl implements PostingResultDubboService { // 过账结果 Dubbo 提供者
    private final PostingResultServiceImpl postingResultService; // 委托给本地 Spring 服务

    public PostingResultDubboServiceImpl(PostingResultServiceImpl postingResultService) { // 构造注入
        this.postingResultService = postingResultService; // 保存服务引用
    }

    @Override
    public PostingResult getByIdempotencyKey(PostingByIdempotencyKeyQuery query) { // RPC：按幂等键查过账结果
        return postingResultService.getByIdempotencyKey(query); // 转发至 core 层
    }

    @Override
    public PostingResult getByTransactionNo(PostingByTransactionNoQuery query) { // RPC：按交易号查过账结果
        return postingResultService.getByTransactionNo(query); // 转发至 core 层
    }
}
