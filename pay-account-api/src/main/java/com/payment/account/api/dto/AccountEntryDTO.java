package com.payment.account.api.dto; // DTO 类所在包

import java.math.BigDecimal; // 高精度金额类型
import java.time.LocalDateTime; // 本地日期时间类型

/**
 * 账户流水 DTO。
 */
public class AccountEntryDTO {

    private String entryNo; // 分录单号
    private String txnNo; // 关联事务单号
    private String accountNo; // 账户号
    private Integer direction; // 分录方向
    private BigDecimal amount; // 变动金额
    private BigDecimal beforeAvail; // 变动前可用余额
    private BigDecimal afterAvail; // 变动后可用余额
    private LocalDateTime createTime; // 创建时间

    /**
     * 获取分录单号
     *
     * @return 分录单号
     */
    public String getEntryNo() {
        return entryNo; // 返回分录单号
    }

    /**
     * 设置分录单号
     *
     * @param entryNo 分录单号
     */
    public void setEntryNo(String entryNo) {
        this.entryNo = entryNo; // 赋值分录单号
    }

    /**
     * 获取事务单号
     *
     * @return 事务单号
     */
    public String getTxnNo() {
        return txnNo; // 返回事务单号
    }

    /**
     * 设置事务单号
     *
     * @param txnNo 事务单号
     */
    public void setTxnNo(String txnNo) {
        this.txnNo = txnNo; // 赋值事务单号
    }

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
     * 获取分录方向
     *
     * @return 方向编码
     */
    public Integer getDirection() {
        return direction; // 返回分录方向
    }

    /**
     * 设置分录方向
     *
     * @param direction 方向编码
     */
    public void setDirection(Integer direction) {
        this.direction = direction; // 赋值分录方向
    }

    /**
     * 获取变动金额
     *
     * @return 变动金额
     */
    public BigDecimal getAmount() {
        return amount; // 返回变动金额
    }

    /**
     * 设置变动金额
     *
     * @param amount 变动金额
     */
    public void setAmount(BigDecimal amount) {
        this.amount = amount; // 赋值变动金额
    }

    /**
     * 获取变动前可用余额
     *
     * @return 变动前可用余额
     */
    public BigDecimal getBeforeAvail() {
        return beforeAvail; // 返回变动前可用余额
    }

    /**
     * 设置变动前可用余额
     *
     * @param beforeAvail 变动前可用余额
     */
    public void setBeforeAvail(BigDecimal beforeAvail) {
        this.beforeAvail = beforeAvail; // 赋值变动前可用余额
    }

    /**
     * 获取变动后可用余额
     *
     * @return 变动后可用余额
     */
    public BigDecimal getAfterAvail() {
        return afterAvail; // 返回变动后可用余额
    }

    /**
     * 设置变动后可用余额
     *
     * @param afterAvail 变动后可用余额
     */
    public void setAfterAvail(BigDecimal afterAvail) {
        this.afterAvail = afterAvail; // 赋值变动后可用余额
    }

    /**
     * 获取创建时间
     *
     * @return 创建时间
     */
    public LocalDateTime getCreateTime() {
        return createTime; // 返回创建时间
    }

    /**
     * 设置创建时间
     *
     * @param createTime 创建时间
     */
    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime; // 赋值创建时间
    }
}
