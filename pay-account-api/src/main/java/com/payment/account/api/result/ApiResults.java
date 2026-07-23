package com.payment.account.api.result;

import com.payment.account.api.dto.ApiDtos.AccountDto;
import com.payment.account.common.enums.BizType;
import com.payment.account.common.enums.TxnStatus;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class ApiResults {
    private ApiResults() {
    }

    public record OpenAccountResult(
            String requestId,
            String accountNo,
            AccountDto account,
            boolean idempotent
    ) implements Serializable {
    }

    public record PostingResult(
            String requestId,
            String transactionNo,
            String bizNo,
            BizType bizType,
            TxnStatus status,
            boolean idempotent,
            List<String> voucherNos,
            LocalDate accountingDate,
            String errorCode,
            String errorMessage,
            boolean retryable,
            Instant processedAt
    ) implements Serializable {
        public PostingResult {
            voucherNos = voucherNos == null ? List.of() : List.copyOf(voucherNos);
        }
    }

    public record PageResult<T extends Serializable>(
            List<T> items,
            String nextCursor,
            boolean hasMore,
            Instant dataAt
    ) implements Serializable {
        public PageResult {
            items = items == null ? List.of() : List.copyOf(items);
        }
    }

    public record TrialBalanceResult(
            LocalDate accountingDate,
            String currency,
            BigDecimal debitTotal,
            BigDecimal creditTotal,
            boolean balanced,
            Instant calculatedAt
    ) implements Serializable {
    }
}
