package com.payment.account.api.dto; // DTO 类所在包

import com.payment.account.common.enums.OwnerType; // 账户主体类型枚举
import jakarta.validation.constraints.NotBlank; // 非空字符串校验注解
import jakarta.validation.constraints.NotNull; // 非空对象校验注解

/**
 * 开户请求。
 */
public class OpenAccountRequest {

    @NotNull
    private Long ownerId; // 主体 ID

    @NotNull
    private OwnerType ownerType; // 主体类型

    @NotBlank
    private String ownerName; // 主体名称

    private String currency = "CNY"; // 币种，默认人民币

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
     * 获取主体名称
     *
     * @return 主体名称
     */
    public String getOwnerName() {
        return ownerName; // 返回主体名称
    }

    /**
     * 设置主体名称
     *
     * @param ownerName 主体名称
     */
    public void setOwnerName(String ownerName) {
        this.ownerName = ownerName; // 赋值主体名称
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
