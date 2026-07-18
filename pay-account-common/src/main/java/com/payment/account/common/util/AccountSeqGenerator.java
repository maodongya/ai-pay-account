package com.payment.account.common.util; // 工具类所在包

import java.time.LocalDate; // 本地日期类型，用于单号日期段
import java.time.format.DateTimeFormatter; // 日期格式化工具
import java.util.concurrent.atomic.AtomicLong; // 原子长整型，保证序号线程安全

/**
 * 账务单号生成器（本地 JVM 序号，生产可替换 Redis 实现）。
 */
public final class AccountSeqGenerator {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyyMMdd"); // 日期格式 yyyyMMdd
    private static final AtomicLong TXN_SEQ = new AtomicLong(1); // 事务单号序号计数器
    private static final AtomicLong ENTRY_SEQ = new AtomicLong(1); // 分录单号序号计数器
    private static final AtomicLong LEDGER_SEQ = new AtomicLong(1); // 总账单号序号计数器

    private AccountSeqGenerator() { // 私有构造，禁止实例化
    }

    /**
     * 生成账务事务单号
     *
     * @return 事务单号，格式 AC + 日期 + 10 位序号
     */
    public static String txnNo() {
        return "AC" + LocalDate.now().format(DATE) + String.format("%010d", TXN_SEQ.getAndIncrement()); // 拼接前缀、日期与自增序号
    }

    /**
     * 生成账户分录单号
     *
     * @return 分录单号，格式 AE + 日期 + 10 位序号
     */
    public static String entryNo() {
        return "AE" + LocalDate.now().format(DATE) + String.format("%010d", ENTRY_SEQ.getAndIncrement()); // 拼接前缀、日期与自增序号
    }

    /**
     * 生成总账分录单号
     *
     * @return 总账单号，格式 LE + 日期 + 10 位序号
     */
    public static String ledgerNo() {
        return "LE" + LocalDate.now().format(DATE) + String.format("%010d", LEDGER_SEQ.getAndIncrement()); // 拼接前缀、日期与自增序号
    }
}
