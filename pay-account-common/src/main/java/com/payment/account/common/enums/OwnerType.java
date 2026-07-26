package com.payment.account.common.enums; // 主体类型枚举所在包

public enum OwnerType { // 账户所属主体类型
    PLATFORM(1), // 平台
    MERCHANT(2), // 商户
    USER(3), // 用户
    AGENT(4), // 代理商
    PARTNER(5); // 合作伙伴

    private final int code; // 持久化/路由用整型编码

    OwnerType(int code) { // 枚举构造：绑定编码
        this.code = code; // 赋值主体类型编码
    }

    public int getCode() { // 获取整型编码
        return code; // 返回 code
    }

    public static OwnerType fromCode(int code) { // 按编码反查枚举
        for (OwnerType value : values()) { // 遍历所有枚举值
            if (value.code == code) { // 编码匹配
                return value; // 返回对应枚举
            }
        }
        throw new IllegalArgumentException("Unknown owner type: " + code); // 未知编码抛异常
    }
}
