package com.payment.account.api.dubbo; // RPC 契约常量所在包

public final class RpcContractConstants { // Dubbo 服务版本与分组常量
    public static final String VERSION = "1.0.0"; // 接口版本号
    public static final String WRITE_GROUP = "account-write"; // 写服务 Dubbo 分组
    public static final String QUERY_GROUP = "account-query"; // 查询服务 Dubbo 分组

    private RpcContractConstants() { // 私有构造：禁止实例化
    }
}
