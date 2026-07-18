package com.payment.account.api.dto; // DTO 类所在包

import com.payment.account.common.enums.AccountType; // 账户类型枚举
import com.payment.account.common.enums.OwnerType; // 账户主体类型枚举

/**
 * 账户信息 DTO。
 */
public class AccountDTO {

    private String accountNo; // 账户号
    private Long ownerId; // 主体 ID
    private OwnerType ownerType; // 主体类型
    private AccountType accountType; // 账户类型
    private String currency; // 币种
    private Integer status; // 账户状态

    /**
     * 获取账户号
     *
     * @return 账户号
     */
    public String getAccountNo() {
        return accountNo; // 返回账户号
    }

    /**
     * 设置账户号
     *
     * @param accountNo 账户号
     */
    public void setAccountNo(String accountNo) {
        this.accountNo = accountNo; // 赋值账户号
    }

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
     * 获取主体类型
     *
     * @return 主体类型
     */
    public OwnerType getOwnerType() {
        return ownerType; // 返回主体类型
    }

    /**
     * 设置主体类型
     *
     * @param ownerType 主体类型
     */
    public void setOwnerType(OwnerType ownerType) {
        this.ownerType = ownerType; // 赋值主体类型
    }

    /**
     * 获取账户类型
     *
     * @return 账户类型
     */
    public AccountType getAccountType() {
        return accountType; // 返回账户类型
    }

    /**
     * 设置账户类型
     *
     * @param accountType 账户类型
     */
    public void setAccountType(AccountType accountType) {
        this.accountType = accountType; // 赋值账户类型
    }

    /**
     * 获取币种
     *
     * @return 币种代码
     */
    public String getCurrency() {
        return currency; // 返回币种
    }

    /**
     * 设置币种
     *
     * @param currency 币种代码
     */
    public void setCurrency(String currency) {
        this.currency = currency; // 赋值币种
    }

    /**
     * 获取账户状态
     *
     * @return 状态编码
     */
    public Integer getStatus() {
        return status; // 返回账户状态
    }

    /**
     * 设置账户状态
     *
     * @param status 状态编码
     */
    public void setStatus(Integer status) {
        this.status = status; // 赋值账户状态
    }
}
