package com.payment.account.api.dubbo; // Dubbo 账户写 RPC 契约所在包

import com.payment.account.api.service.AccountService; // 账户写应用服务接口

/**
 * Dubbo account contract. Provider annotations and transport configuration belong to access. // Dubbo 账户契约；Provider 注解与传输配置在 access 模块
 */
public interface AccountDubboService extends AccountService { // Dubbo 账户写服务
}
