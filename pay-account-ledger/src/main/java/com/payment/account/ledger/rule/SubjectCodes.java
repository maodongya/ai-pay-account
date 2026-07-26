package com.payment.account.ledger.rule; // 会计科目编码常量所在包

public final class SubjectCodes { // 预定义会计科目编码
    public static final String BANK_DEPOSIT = "100201"; // 银行存款科目
    public static final String CHANNEL_RESERVE = "100202"; // 渠道备付金科目
    public static final String USER_RECEIPTS_IN_ADVANCE = "220301"; // 用户预收账款科目
    public static final String MERCHANT_PAYABLE = "220302"; // 商户应付账款科目
    public static final String MERCHANT_PAYABLE_SUSPENSE = "220303"; // 商户应付暂挂科目
    public static final String PLATFORM_SERVICE_REVENUE = "600101"; // 平台服务收入科目
    public static final String MARKETING_EXPENSE = "660101"; // 营销费用科目
    public static final String SETTLEMENT_CLEARING = "224101"; // 结算清算科目
    private SubjectCodes() { } // 私有构造，禁止实例化
}
