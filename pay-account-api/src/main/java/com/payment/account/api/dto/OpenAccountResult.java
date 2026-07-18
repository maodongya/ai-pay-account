package com.payment.account.api.dto; // DTO 类所在包

import java.util.List; // 列表集合类型

/**
 * 开户结果。
 */
public class OpenAccountResult {

    private Long ownerId; // 主体 ID
    private List<AccountDTO> accounts; // 已开立的账户列表

    /**
     * 获取主体 ID
     *
     * @return 主体 ID
     */
    public Long getOwnerId() {
        return ownerId; // 返回主体 ID
    }

    /**
     * 设置主体 ID
     *
     * @param ownerId 主体 ID
     */
    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId; // 赋值主体 ID
    }

    /**
     * 获取账户列表
     *
     * @return 账户列表
     */
    public List<AccountDTO> getAccounts() {
        return accounts; // 返回账户列表
    }

    /**
     * 设置账户列表
     *
     * @param accounts 账户列表
     */
    public void setAccounts(List<AccountDTO> accounts) {
        this.accounts = accounts; // 赋值账户列表
    }
}
