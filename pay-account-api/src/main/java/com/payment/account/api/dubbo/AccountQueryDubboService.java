package com.payment.account.api.dubbo; // Dubbo 账户查询 RPC 契约所在包

import com.payment.account.api.service.AccountQueryService; // 账户查询应用服务接口

/**
 * Dubbo balance, account-flow, voucher and trial-balance query contract. // Dubbo 余额、流水、凭证与试算平衡查询契约
 */
public interface AccountQueryDubboService extends AccountQueryService { // Dubbo 查询服务（继承 AccountQueryService）
}
