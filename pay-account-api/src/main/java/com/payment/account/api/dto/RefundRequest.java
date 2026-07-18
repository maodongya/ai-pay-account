package com.payment.account.api.dto; // DTO 类所在包

import jakarta.validation.constraints.NotBlank; // 非空字符串校验注解
import jakarta.validation.constraints.NotNull; // 非空对象校验注解

import java.math.BigDecimal; // 高精度金额类型

/**
 * 退款请求。
 */
public class RefundRequest {

    @NotBlank
    private String bizNo; // 业务单号

    @NotNull
    private Long userId; // 用户 ID

    @NotNull
    private Long merchantId; // 商户 ID

    @NotNull
    private BigDecimal amount; // 退款金额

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
     * 获取用户 ID
     *
     * @return 用户 ID
     */
    public Long getUserId() {
        return userId; // 返回用户 ID
    }

    /**
     * 设置用户 ID
     *
     * @param userId 用户 ID
     */
    public void setUserId(Long userId) {
        this.userId = userId; // 赋值用户 ID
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
     * 获取退款金额
     *
     * @return 退款金额
     */
    public BigDecimal getAmount() {
        return amount; // 返回退款金额
    }

    /**
     * 设置退款金额
     *
     * @param amount 退款金额
     */
    public void setAmount(BigDecimal amount) {
        this.amount = amount; // 赋值退款金额
    }
}
