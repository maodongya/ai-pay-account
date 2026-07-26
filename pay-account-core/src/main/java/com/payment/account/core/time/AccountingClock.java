package com.payment.account.core.time; // 会计时钟接口所在包

import java.time.Instant; // 时间点类型
import java.time.LocalDate; // 本地日期类型

public interface AccountingClock { // 会计时钟接口，提供当前时刻与会计日

    Instant now(); // 获取当前 UTC 时刻

    LocalDate accountingDate(); // 获取当前会计日期
}
