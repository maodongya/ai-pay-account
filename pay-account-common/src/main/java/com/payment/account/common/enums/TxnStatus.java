package com.payment.account.common.enums;

/**
 * Public transaction status. INIT is always exposed as PROCESSING, never as failure.
 */
public enum TxnStatus {
    PROCESSING(false),
    SUCCEEDED(true),
    FAILED(true),
    UNKNOWN(false);

    private final boolean terminal;

    TxnStatus(boolean terminal) {
        this.terminal = terminal;
    }

    public boolean isTerminal() {
        return terminal;
    }
}
