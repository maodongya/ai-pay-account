package com.payment.account.api.dto; // DTO 类所在包

import jakarta.validation.constraints.NotBlank; // 非空字符串校验注解
import jakarta.validation.constraints.NotNull; // 非空对象校验注解

import java.math.BigDecimal; // 高精度金额类型

/**
 * 商户结算金额操作请求（入账/冻结/扣减/解冻/扣款）。
 */
public class SettleAmountRequest {

    @NotBlank
    private String bizNo; // 业务单号

    @NotNull
    private Long merchantId; // 商户 ID

    @NotNull
    private BigDecimal amount; // 操作金额

    private BigDecimal platformFee; // 平台手续费（可选）

    /**
     * 获取业务单号
     *
     * @return 业务单号
     */
    public String getBizNo() {
        return bizNo; // 返回业务单号
    }

    /**
     * 设置业务单号
     *
     * @param bizNo 业务单号
     */
    public void setBizNo(String bizNo) {
        this.bizNo = bizNo; // 赋值业务单号
    }

    /**
     * 获取商户 ID
     *
     * @return 商户 ID
     */
    public Long getMerchantId() {
        return merchantId; // 返回商户 ID
    }

    /**
     * 设置商户 ID
     *
     * @param merchantId 商户 ID
     */
    public void setMerchantId(Long merchantId) {
        this.merchantId = merchantId; // 赋值商户 ID
    }

    /**
     * 获取操作金额
     *
     * @return 操作金额
     */
    public BigDecimal getAmount() {
        return amount; // 返回操作金额
    }

    /**
     * 设置操作金额
     *
     * @param amount 操作金额
     */
    public void setAmount(BigDecimal amount) {
        this.amount = amount; // 赋值操作金额
    }

    /**
     * 获取平台手续费
     *
     * @return 平台手续费
     */
    public BigDecimal getPlatformFee() {
        return platformFee; // 返回平台手续费
    }

    /**
     * 设置平台手续费
     *
     * @param platformFee 平台手续费
     */
    public void setPlatformFee(BigDecimal platformFee) {
        this.platformFee = platformFee; // 赋值平台手续费
    }
}
