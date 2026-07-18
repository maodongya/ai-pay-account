package com.payment.account.api.service; // 服务接口所在包

import java.time.LocalDate; // 本地日期类型

/**
 * 总账服务契约。
 */
public interface LedgerService {

    void syncToErp(LocalDate bizDate); // 同步指定业务日总账至 ERP

    boolean isBalanced(LocalDate bizDate); // 校验指定业务日总账是否借贷平衡
}
