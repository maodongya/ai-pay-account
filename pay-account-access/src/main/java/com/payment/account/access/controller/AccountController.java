package com.payment.account.access.controller; // 账户查询与开户控制器所在包

import com.payment.account.api.dto.AccountDTO; // 账户信息 DTO
import com.payment.account.api.dto.AccountEntryDTO; // 账户流水 DTO
import com.payment.account.api.dto.OpenAccountRequest; // 开户请求 DTO
import com.payment.account.api.dto.OpenAccountResult; // 开户结果 DTO
import com.payment.account.api.service.AccountService; // 账户服务接口
import com.payment.account.common.enums.OwnerType; // 账户归属类型枚举
import com.payment.account.common.model.ApiResponse; // 统一 API 响应包装
import jakarta.validation.Valid; // 请求参数校验注解
import org.springframework.web.bind.annotation.GetMapping; // GET 请求映射
import org.springframework.web.bind.annotation.PostMapping; // POST 请求映射
import org.springframework.web.bind.annotation.RequestBody; // 请求体参数注解
import org.springframework.web.bind.annotation.RequestMapping; // 类级路径映射
import org.springframework.web.bind.annotation.RequestParam; // 查询参数注解
import org.springframework.web.bind.annotation.RestController; // REST 控制器注解

import java.util.List; // 列表接口

@RestController // 声明 REST 控制器
@RequestMapping("/api/v1/account") // 账户 API 基础路径
public class AccountController { // 账户查询与开户控制器

    private final AccountService accountService; // 账户服务依赖

    public AccountController(AccountService accountService) { // 构造注入账户服务
        this.accountService = accountService; // 保存服务引用
    }

    @PostMapping("/open") // 开户接口
    public ApiResponse<OpenAccountResult> open(@Valid @RequestBody OpenAccountRequest request) { // 处理开户请求
        return ApiResponse.ok(accountService.openAccount(request)); // 调用服务开户并返回成功响应
    }

    @GetMapping("/balance") // 余额查询接口
    public ApiResponse<?> balance(@RequestParam String accountNo) { // 按账号查询余额
        return ApiResponse.ok(accountService.getBalance(accountNo)); // 返回余额信息
    }

    @GetMapping("/list") // 账户列表查询接口
    public ApiResponse<List<AccountDTO>> list(@RequestParam OwnerType ownerType, @RequestParam Long ownerId) { // 按归属查询账户列表
        return ApiResponse.ok(accountService.listAccounts(ownerType, ownerId)); // 返回账户列表
    }

    @GetMapping("/entries") // 账户流水查询接口
    public ApiResponse<List<AccountEntryDTO>> entries(@RequestParam String accountNo,
                                                      @RequestParam(defaultValue = "20") int limit) { // 按账号查询流水，默认 20 条
        return ApiResponse.ok(accountService.listEntries(accountNo, limit)); // 返回流水列表
    }
}
