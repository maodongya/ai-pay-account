package com.payment.account.config; // 应用配置类所在包

import com.payment.account.api.dto.OpenAccountRequest; // 开户请求 DTO
import com.payment.account.common.enums.OwnerType; // 账户归属类型枚举
import com.payment.account.core.service.AccountOpenService; // 开户服务
import org.springframework.boot.ApplicationArguments; // 启动参数接口
import org.springframework.boot.ApplicationRunner; // 启动后执行任务接口
import org.springframework.stereotype.Component; // Spring 组件注解

/**
 * 启动时初始化平台默认账户。
 */
@Component // 注册为 Spring 组件
public class PlatformAccountInitializer implements ApplicationRunner { // 应用启动后初始化平台账户

    private final AccountOpenService accountOpenService; // 开户服务依赖

    public PlatformAccountInitializer(AccountOpenService accountOpenService) { // 构造注入开户服务
        this.accountOpenService = accountOpenService; // 保存服务引用
    }

    @Override // 实现启动回调
    public void run(ApplicationArguments args) { // 应用启动完成后执行
        OpenAccountRequest request = new OpenAccountRequest(); // 创建开户请求
        request.setOwnerId(0L); // 平台归属 ID 固定为 0
        request.setOwnerType(OwnerType.PLATFORM); // 设置归属类型为平台
        request.setOwnerName("Platform"); // 设置平台账户名称
        accountOpenService.openAccount(request); // 执行平台默认账户开户
    }
}
