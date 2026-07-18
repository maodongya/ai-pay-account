package com.payment.account.api.dto; // DTO 类所在包

import jakarta.validation.constraints.NotBlank; // 非空字符串校验注解
import jakarta.validation.constraints.NotNull; // 非空对象校验注解

import java.math.BigDecimal; // 高精度金额类型

/**
 * 用户充值请求。
 */
public class RechargeRequest {

    @NotBlank
    private String bizNo; // 业务单号

    @NotNull
    private Long userId; // 用户 ID

    @NotNull
    private BigDecimal amount; // 充值金额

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
     * 获取充值金额
     *
     * @return 充值金额
     */
    public BigDecimal getAmount() {
        return amount; // 返回充值金额
    }

    /**
     * 设置充值金额
     *
     * @param amount 充值金额
     */
    public void setAmount(BigDecimal amount) {
        this.amount = amount; // 赋值充值金额
    }
}
