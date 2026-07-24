package com.payment.account.access.dubbo; // Dubbo 接入层：账户查询

import com.payment.account.api.dto.ApiDtos.AccountEntryDto; // 子账分录 DTO
import com.payment.account.api.dto.ApiDtos.BalanceDto; // 余额 DTO
import com.payment.account.api.dto.ApiDtos.VoucherDto; // 凭证 DTO
import com.payment.account.api.dubbo.AccountQueryDubboService; // 查询 Dubbo 接口
import com.payment.account.api.dubbo.RpcContractConstants; // RPC 常量
import com.payment.account.api.query.AccountQueries.AccountEntriesQuery; // 流水查询
import com.payment.account.api.query.AccountQueries.BalanceQuery; // 余额查询
import com.payment.account.api.query.LedgerQueries.TrialBalanceQuery; // 试算平衡查询
import com.payment.account.api.query.LedgerQueries.VoucherQuery; // 凭证查询
import com.payment.account.api.result.ApiResults.PageResult; // 分页结果
import com.payment.account.api.result.ApiResults.TrialBalanceResult; // 试算结果
import com.payment.account.core.service.impl.AccountQueryServiceImpl; // 核心查询服务
import org.apache.dubbo.config.annotation.DubboService; // Dubbo 注解

@DubboService(group = RpcContractConstants.QUERY_GROUP, version = RpcContractConstants.VERSION, retries = 0) // 查询组
public class AccountQueryDubboServiceImpl implements AccountQueryDubboService { // 账户查询 Dubbo 提供者
    private final AccountQueryServiceImpl accountQueryService; // 本地查询服务

    public AccountQueryDubboServiceImpl(AccountQueryServiceImpl accountQueryService) { // 构造注入
        this.accountQueryService = accountQueryService; // 保存引用
    }

    @Override
    public BalanceDto getBalance(BalanceQuery query) { // RPC：查余额
        return accountQueryService.getBalance(query); // 转发 core
    }

    @Override
    public PageResult<AccountEntryDto> listEntries(AccountEntriesQuery query) { // RPC：查子账流水
        return accountQueryService.listEntries(query); // 转发 core
    }

    @Override
    public VoucherDto getVoucher(VoucherQuery query) { // RPC：查总账凭证
        return accountQueryService.getVoucher(query); // 转发 core
    }

    @Override
    public TrialBalanceResult getTrialBalance(TrialBalanceQuery query) { // RPC：试算平衡
        return accountQueryService.getTrialBalance(query); // 转发 core
    }
}
