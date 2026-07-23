package com.payment.account.core.time;

import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

@Component
public class SystemAccountingClock implements AccountingClock {

    private final Clock clock;

    public SystemAccountingClock() {
        this(Clock.systemUTC());
    }

    SystemAccountingClock(Clock clock) {
        this.clock = clock;
    }

    @Override
    public Instant now() {
        return clock.instant();
    }

    @Override
    public LocalDate accountingDate() {
        return LocalDate.now(clock.withZone(ZoneOffset.UTC));
    }
}
