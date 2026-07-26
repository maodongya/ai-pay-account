package com.payment.account.mq.config;

import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "pay.account.mq")
public class AccountMqProperties {

    private boolean enabled = false;
    private String defaultTenantId = "TENANT_DEMO";
    private List<String> callerWhitelist = new ArrayList<>(List.of("ai-pay-settle"));
    private boolean rejectSyncOnlyOnMq = true;
    private int outboxBatchSize = 100;
    private long outboxScanIntervalMs = 1000L;

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getDefaultTenantId() {
        return defaultTenantId;
    }

    public void setDefaultTenantId(String defaultTenantId) {
        this.defaultTenantId = defaultTenantId;
    }

    public List<String> getCallerWhitelist() {
        return callerWhitelist;
    }

    public void setCallerWhitelist(List<String> callerWhitelist) {
        this.callerWhitelist = callerWhitelist;
    }

    public boolean isRejectSyncOnlyOnMq() {
        return rejectSyncOnlyOnMq;
    }

    public void setRejectSyncOnlyOnMq(boolean rejectSyncOnlyOnMq) {
        this.rejectSyncOnlyOnMq = rejectSyncOnlyOnMq;
    }

    public int getOutboxBatchSize() {
        return outboxBatchSize;
    }

    public void setOutboxBatchSize(int outboxBatchSize) {
        this.outboxBatchSize = outboxBatchSize;
    }

    public long getOutboxScanIntervalMs() {
        return outboxScanIntervalMs;
    }

    public void setOutboxScanIntervalMs(long outboxScanIntervalMs) {
        this.outboxScanIntervalMs = outboxScanIntervalMs;
    }
}
