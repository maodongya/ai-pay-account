package com.payment.account.core.time;

import java.time.Instant;
import java.time.LocalDate;

public interface AccountingClock {

    Instant now();

    LocalDate accountingDate();
}
