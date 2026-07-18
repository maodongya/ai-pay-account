package com.payment.account; // 集成测试类所在包

import com.payment.account.api.dto.OpenAccountRequest; // 开户请求 DTO
import com.payment.account.api.dto.TxnResult; // 交易结果 DTO
import com.payment.account.api.service.AccountService; // 账户服务接口
import com.payment.account.api.service.AccountTxnService; // 账户交易服务接口
import com.payment.account.api.service.LedgerService; // 总账服务接口
import com.payment.account.common.enums.AccountType; // 账户类型枚举
import com.payment.account.common.enums.OwnerType; // 账户归属类型枚举
import com.payment.account.common.util.AccountNoGenerator; // 账号生成器
import org.junit.jupiter.api.Test; // JUnit 测试方法注解
import org.springframework.beans.factory.annotation.Autowired; // Spring 依赖注入注解
import org.springframework.boot.test.context.SpringBootTest; // Spring Boot 集成测试注解

import java.math.BigDecimal; // 高精度金额类型
import java.time.LocalDate; // 业务日期类型

import static org.junit.jupiter.api.Assertions.assertEquals; // 断言相等
import static org.junit.jupiter.api.Assertions.assertTrue; // 断言为真

@SpringBootTest(properties = "spring.profiles.active=h2") // 使用 H2 内存库启动集成测试
class PostingFlowIntegrationTest { // 过账流程集成测试

    @Autowired // 注入账户服务
    private AccountService accountService; // 账户服务实例

    @Autowired // 注入交易服务
    private AccountTxnService txnService; // 账户交易服务实例

    @Autowired // 注入总账服务
    private LedgerService ledgerService; // 总账服务实例

    @Test // 充值-支付-退款完整流程测试
    void rechargePayRefundFlow() { // 验证充值、支付、退款及借贷平衡
        long userId = 2001L; // 测试用户 ID
        long merchantId = 100001L; // 测试商户 ID
        open(OwnerType.USER, userId, "User2001"); // 为用户开户
        open(OwnerType.MERCHANT, merchantId, "Merchant100001"); // 为商户开户

        txnService.recharge("RC001", userId, new BigDecimal("500.00")); // 充值 500 元
        assertEquals(new BigDecimal("500.00"), walletBalance(userId)); // 断言钱包余额为 500

        txnService.pay("PY001", userId, merchantId, new BigDecimal("100.00")); // 支付 100 元
        assertEquals(new BigDecimal("400.00"), walletBalance(userId)); // 断言钱包余额为 400

        String merchantNo = accountNo(OwnerType.MERCHANT, merchantId, AccountType.MERCHANT_SETTLE); // 获取商户结算账号
        assertEquals(new BigDecimal("100.00"), accountService.getBalance(merchantNo).getAvailable()); // 断言商户结算余额为 100

        txnService.refund("RF001", userId, merchantId, new BigDecimal("30.00")); // 退款 30 元
        assertEquals(new BigDecimal("430.00"), walletBalance(userId)); // 断言钱包余额为 430
        assertTrue(ledgerService.isBalanced(LocalDate.now())); // 断言当日总账借贷平衡
    }

    @Test // 幂等过账测试
    void idempotentPosting() { // 验证重复业务号返回相同结果
        long userId = 2002L; // 测试用户 ID
        open(OwnerType.USER, userId, "User2002"); // 为用户开户

        TxnResult first = txnService.recharge("RC-IDEM", userId, new BigDecimal("10.00")); // 首次充值
        TxnResult second = txnService.recharge("RC-IDEM", userId, new BigDecimal("10.00")); // 重复充值
        assertEquals(first.getTxnNo(), second.getTxnNo()); // 断言交易号相同
        assertTrue(second.isIdempotent()); // 断言第二次为幂等命中
        assertEquals(new BigDecimal("10.00"), walletBalance(userId)); // 断言余额仅增加一次
    }

    @Test // 商户结算提现流程测试
    void merchantSettleWithdrawFlow() { // 验证结算入账、冻结、扣款流程
        long merchantId = 100002L; // 测试商户 ID
        open(OwnerType.MERCHANT, merchantId, "Merchant100002"); // 为商户开户

        txnService.creditMerchantSettle("CL001", merchantId, new BigDecimal("905.89"), new BigDecimal("6.00")); // 结算入账
        String settleNo = accountNo(OwnerType.MERCHANT, merchantId, AccountType.MERCHANT_SETTLE); // 获取结算账号
        assertEquals(new BigDecimal("905.89"), accountService.getBalance(settleNo).getAvailable()); // 断言结算可用余额

        txnService.freezeForWithdraw("ST-FZ001", merchantId, new BigDecimal("500.00")); // 冻结 500 元用于提现
        assertEquals(new BigDecimal("405.89"), accountService.getBalance(settleNo).getAvailable()); // 断言结算可用余额减少

        String frozenNo = accountNo(OwnerType.MERCHANT, merchantId, AccountType.MERCHANT_FROZEN); // 获取冻结账号
        assertEquals(new BigDecimal("500.00"), accountService.getBalance(frozenNo).getAvailable()); // 断言冻结余额为 500

        txnService.deductFrozen("ST-DD001", merchantId, new BigDecimal("500.00")); // 从冻结账户扣款
        assertEquals(new BigDecimal("0.00"), accountService.getBalance(frozenNo).getAvailable()); // 断言冻结余额清零
        assertTrue(ledgerService.isBalanced(LocalDate.now())); // 断言当日总账借贷平衡
    }

    @Test // 余额不足支付测试
    void payInsufficientBalance() { // 验证余额不足时抛出业务异常
        long userId = 2003L; // 测试用户 ID
        long merchantId = 100003L; // 测试商户 ID
        open(OwnerType.USER, userId, "User2003"); // 为用户开户
        open(OwnerType.MERCHANT, merchantId, "Merchant100003"); // 为商户开户

        org.junit.jupiter.api.Assertions.assertThrows( // 断言抛出指定异常
                com.payment.account.common.exception.BizException.class, // 期望业务异常类型
                () -> txnService.pay("PY-FAIL", userId, merchantId, new BigDecimal("9999.00"))); // 超额支付应失败
    }

    private void open(OwnerType type, long ownerId, String name) { // 辅助方法：开户
        OpenAccountRequest req = new OpenAccountRequest(); // 创建开户请求
        req.setOwnerId(ownerId); // 设置归属 ID
        req.setOwnerType(type); // 设置归属类型
        req.setOwnerName(name); // 设置归属名称
        accountService.openAccount(req); // 执行开户
    }

    private BigDecimal walletBalance(long userId) { // 辅助方法：查询用户钱包可用余额
        return accountService.getBalance(accountNo(OwnerType.USER, userId, AccountType.USER_WALLET)).getAvailable(); // 返回钱包可用余额
    }

    private String accountNo(OwnerType ownerType, long ownerId, AccountType accountType) { // 辅助方法：生成账号
        return AccountNoGenerator.generate(ownerType, accountType, ownerId, "CNY"); // 按规则生成 CNY 账号
    }
}
