package com.payment.account.ledger.rule; // 默认科目映射实现所在包

import java.util.Map; // 映射表类型
import java.util.Objects; // 空值校验工具

public final class DefaultSubjectMapping implements SubjectMapping { // 内置账户类型到科目的默认映射
    private final Map<String, String> mappings; // 账户类型 -> 科目编码映射表
    public DefaultSubjectMapping() { // 无参构造，使用内置默认映射
        this(Map.of( // 委托给 Map 构造器
            "USER_BALANCE", SubjectCodes.USER_RECEIPTS_IN_ADVANCE, // 用户余额 -> 预收账款
            "MERCHANT_PAYABLE", SubjectCodes.MERCHANT_PAYABLE, // 商户应付 -> 应付账款
            "MERCHANT_PAYABLE_SUSPENSE", SubjectCodes.MERCHANT_PAYABLE_SUSPENSE, // 商户应付暂挂
            "CHANNEL_RESERVE", SubjectCodes.CHANNEL_RESERVE, // 渠道备付金
            "PLATFORM_BANK", SubjectCodes.BANK_DEPOSIT, // 平台银行账户 -> 银行存款
            "SETTLEMENT_CLEARING", SubjectCodes.SETTLEMENT_CLEARING)); // 结算清算
    }
    public DefaultSubjectMapping(Map<String, String> mappings) { this.mappings = Map.copyOf(mappings); } // 自定义映射表，拷贝为不可变 Map
    @Override public String subjectFor(String accountType) { // 根据账户类型查科目编码
        String subject = mappings.get(Objects.requireNonNull(accountType, "accountType")); // 查找映射，账户类型非空
        if (subject == null) throw new IllegalArgumentException("no subject mapping for account type: " + accountType); // 无映射则抛异常
        return subject; // 返回科目编码
    }
}
