package com.payment.account.mq.converter;

import com.payment.account.api.command.PostingCommands.MerchantSettleCommand;
import com.payment.account.common.enums.BizType;
import com.payment.account.mq.message.PostingCommandEnvelope;
import com.payment.account.mq.message.PostingCommandType;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

class PostingMessageConverterTest {

    @Test
    void convertsSettleCreditWithMerchantIncomeAlias() {
        PostingCommandEnvelope envelope = new PostingCommandEnvelope(
                "1.0",
                "MSG-001",
                PostingCommandType.SETTLE_CREDIT,
                "trace-1",
                Instant.parse("2026-07-27T12:00:00Z"),
                new com.payment.account.api.command.WriteContext(
                        "TENANT_DEMO",
                        "ai-pay-settle",
                        "req-1",
                        "CL001",
                        BizType.SETTLE_CREDIT,
                        Instant.parse("2026-07-27T11:59:58Z")),
                Map.of(
                        "merchantId", "10001",
                        "merchantIncome", "905.89",
                        "platformFee", "6.00",
                        "currency", "CNY"));

        Object command = PostingMessageConverter.toCommand(envelope);
        assertInstanceOf(MerchantSettleCommand.class, command);
        MerchantSettleCommand settle = (MerchantSettleCommand) command;
        assertEquals("10001", settle.merchantId());
        assertEquals("905.89", settle.settlementAmount().value().toPlainString());
        assertEquals("6.00", settle.platformFee().value().toPlainString());
    }
}
