package com.payment.account.common.enums; // 枚举类所在包

/**
 * 账户主体类型。
 */
public enum OwnerType {
    PLATFORM(1), // 平台
    MERCHANT(2), // 商户
    USER(3), // 用户
    AGENT(4), // 代理商
    PARTNER(5); // 合作伙伴

    private final int code; // 主体类型编码

    OwnerType(int code) { // 枚举构造，绑定编码
        this.code = code; // 设置类型编码
    }

    /**
     * 获取主体类型编码
     *
     * @return 类型编码
     */
    public int getCode() {
        return code; // 返回类型编码
    }

    /**
     * 根据编码解析主体类型
     *
     * @param code 类型编码
     * @return 对应的主体类型枚举
     */
    public static OwnerType fromCode(int code) {
        for (OwnerType type : values()) { // 遍历所有枚举值
            if (type.code == code) { // 匹配编码
                return type; // 返回匹配的枚举
            }
        }
        throw new IllegalArgumentException("Unknown OwnerType code: " + code); // 未知编码则抛异常
    }
}
