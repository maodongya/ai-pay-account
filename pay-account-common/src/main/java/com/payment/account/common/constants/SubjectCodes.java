package com.payment.account.common.constants; // 常量类所在包

/**
 * 会计科目编码常量。
 */
public final class SubjectCodes {

    public static final String RESERVE = "1002"; // 备付金科目编码
    public static final String USER_LIABILITY = "2001"; // 用户负债科目编码
    public static final String MERCHANT_PAYABLE = "2201"; // 商户应付科目编码
    public static final String FEE_INCOME = "6001"; // 手续费收入科目编码

    private SubjectCodes() { // 私有构造，禁止实例化
    }
}
