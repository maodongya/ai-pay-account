package com.payment.account.api.dto; // DTO 类所在包

import java.math.BigDecimal; // 高精度金额类型

/**
 * 账户余额 DTO。
 */
public class BalanceDTO {

    private String accountNo; // 账户号
    private BigDecimal available; // 可用余额
    private BigDecimal frozen; // 冻结金额
    private BigDecimal inTransit; // 在途金额
    private String currency; // 币种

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
     * 获取可用余额
     *
     * @return 可用余额
     */
    public BigDecimal getAvailable() {
        return available; // 返回可用余额
    }

    /**
     * 设置可用余额
     *
     * @param available 可用余额
     */
    public void setAvailable(BigDecimal available) {
        this.available = available; // 赋值可用余额
    }

    /**
     * 获取冻结金额
     *
     * @return 冻结金额
     */
    public BigDecimal getFrozen() {
        return frozen; // 返回冻结金额
    }

    /**
     * 设置冻结金额
     *
     * @param frozen 冻结金额
     */
    public void setFrozen(BigDecimal frozen) {
        this.frozen = frozen; // 赋值冻结金额
    }

    /**
     * 获取在途金额
     *
     * @return 在途金额
     */
    public BigDecimal getInTransit() {
        return inTransit; // 返回在途金额
    }

    /**
     * 设置在途金额
     *
     * @param inTransit 在途金额
     */
    public void setInTransit(BigDecimal inTransit) {
        this.inTransit = inTransit; // 赋值在途金额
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
}
