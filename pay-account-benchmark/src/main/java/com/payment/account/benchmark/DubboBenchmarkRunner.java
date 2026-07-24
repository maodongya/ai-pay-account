package com.payment.account.benchmark;

import com.payment.account.api.command.PostingCommands;
import com.payment.account.api.command.WriteContext;
import com.payment.account.api.dubbo.AccountDubboService;
import com.payment.account.api.dubbo.AccountQueryDubboService;
import com.payment.account.api.dubbo.PostingDubboService;
import com.payment.account.api.dubbo.PostingResultDubboService;
import com.payment.account.api.dubbo.RpcContractConstants;
import com.payment.account.api.query.AccountQueries;
import com.payment.account.api.query.LedgerQueries;
import com.payment.account.api.result.ApiResults.PostingResult;
import com.payment.account.common.enums.BizType;
import com.payment.account.common.enums.OwnerType;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.LongSummaryStatistics;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.apache.dubbo.config.annotation.DubboReference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class DubboBenchmarkRunner implements CommandLineRunner {
    private static final Logger log = LoggerFactory.getLogger(DubboBenchmarkRunner.class);

    @DubboReference(
            url = "${benchmark.provider-url}",
            group = RpcContractConstants.QUERY_GROUP,
            version = RpcContractConstants.VERSION,
            timeout = 15000,
            retries = 0,
            check = false)
    private AccountDubboService accountDubboService;

    @DubboReference(
            url = "${benchmark.provider-url}",
            group = RpcContractConstants.QUERY_GROUP,
            version = RpcContractConstants.VERSION,
            timeout = 15000,
            retries = 0,
            check = false)
    private AccountQueryDubboService accountQueryDubboService;

    @DubboReference(
            url = "${benchmark.provider-url}",
            group = RpcContractConstants.WRITE_GROUP,
            version = RpcContractConstants.VERSION,
            timeout = 15000,
            retries = 0,
            check = false)
    private PostingDubboService postingDubboService;

    @DubboReference(
            url = "${benchmark.provider-url}",
            group = RpcContractConstants.QUERY_GROUP,
            version = RpcContractConstants.VERSION,
            timeout = 15000,
            retries = 0,
            check = false)
    private PostingResultDubboService postingResultDubboService;

    @Value("${benchmark.tenant-id}")
    private String tenantId;

    @Value("${benchmark.user-id}")
    private String userId;

    @Value("${benchmark.merchant-id}")
    private String merchantId;

    @Value("${benchmark.user-wallet-account-no}")
    private String userWalletAccountNo;

    @Value("${benchmark.target-tps}")
    private int targetTps;

    @Value("${benchmark.duration-seconds}")
    private int durationSeconds;

    @Override
    public void run(String... args) throws Exception {
        warmup();
        int totalRequests = targetTps * durationSeconds;
        long periodMillis = Math.max(1, 1000L / targetTps);
        log.info("Starting Dubbo benchmark: {} TPS for {}s, total {} requests, period {}ms",
                targetTps, durationSeconds, totalRequests, periodMillis);

        Map<String, AtomicInteger> successCounts = new ConcurrentHashMap<>();
        Map<String, AtomicInteger> failureCounts = new ConcurrentHashMap<>();
        Map<String, List<Long>> latencies = new ConcurrentHashMap<>();
        AtomicReference<String> lastRechargeBizNo = new AtomicReference<>("BENCH-SEED-RECHARGE");
        AtomicReference<String> lastTransactionNo = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(totalRequests);
        Instant startedAt = Instant.now();

        ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(Math.min(16, targetTps));
        for (int i = 0; i < totalRequests; i++) {
            final int seq = i + 1;
            scheduler.schedule(() -> {
                String operation = operationName(seq);
                long begin = System.nanoTime();
                try {
                    switch (seq % 6) {
                        case 0 -> accountQueryDubboService.getBalance(new AccountQueries.BalanceQuery(
                                tenantId, userWalletAccountNo, null, AccountQueries.Consistency.STRONG));
                        case 1 -> accountDubboService.listAccounts(new AccountQueries.AccountsByOwnerQuery(
                                tenantId, OwnerType.USER, userId, null, "CNY"));
                        case 2 -> {
                            String bizNo = "BENCH-RCH-" + seq;
                            PostingResult result = postingDubboService.recharge(new PostingCommands.RechargeCommand(
                                    writeContext(bizNo, BizType.RECHARGE, seq),
                                    userId,
                                    amount("1.00")));
                            lastRechargeBizNo.set(bizNo);
                            lastTransactionNo.set(result.transactionNo());
                        }
                        case 3 -> postingDubboService.pay(new PostingCommands.PayCommand(
                                writeContext("BENCH-PAY-" + seq, BizType.PAY, seq),
                                userId,
                                merchantId,
                                amount("0.50")));
                        case 4 -> postingResultDubboService.getByIdempotencyKey(
                                new LedgerQueries.PostingByIdempotencyKeyQuery(
                                        tenantId, lastRechargeBizNo.get(), BizType.RECHARGE));
                        case 5 -> {
                            String txnNo = lastTransactionNo.get();
                            if (txnNo != null) {
                                postingResultDubboService.getByTransactionNo(
                                        new LedgerQueries.PostingByTransactionNoQuery(tenantId, txnNo));
                            } else {
                                postingResultDubboService.getByIdempotencyKey(
                                        new LedgerQueries.PostingByIdempotencyKeyQuery(
                                                tenantId, lastRechargeBizNo.get(), BizType.RECHARGE));
                            }
                        }
                        default -> throw new IllegalStateException("Unexpected value: " + seq % 6);
                    }
                    recordSuccess(successCounts, latencies, operation, System.nanoTime() - begin);
                } catch (Exception error) {
                    recordFailure(failureCounts, operation);
                    if (failureCounts.get(operation).get() <= 3) {
                        log.warn("Benchmark failure on {} (#{}): {}", operation, seq, error.getMessage());
                    }
                } finally {
                    done.countDown();
                }
            }, (long) seq * periodMillis, TimeUnit.MILLISECONDS);
        }

        done.await(durationSeconds + 120L, TimeUnit.SECONDS);
        scheduler.shutdownNow();
        Duration elapsed = Duration.between(startedAt, Instant.now());
        printReport(totalRequests, elapsed, successCounts, failureCounts, latencies);
        int failures = failureCounts.values().stream().mapToInt(AtomicInteger::get).sum();
        if (failures > 0) {
            throw new IllegalStateException("Benchmark completed with " + failures + " failures");
        }
    }

    private void warmup() throws InterruptedException {
        log.info("Warming up Dubbo connections to {}", tenantId);
        Thread.sleep(2000);
        for (int attempt = 1; attempt <= 10; attempt++) {
            try {
                accountQueryDubboService.getBalance(new AccountQueries.BalanceQuery(
                        tenantId, userWalletAccountNo, null, AccountQueries.Consistency.STRONG));
                log.info("Warmup succeeded on attempt {}", attempt);
                return;
            } catch (Exception error) {
                log.warn("Warmup attempt {} failed: {}", attempt, error.getMessage());
                Thread.sleep(1000);
            }
        }
        throw new IllegalStateException("Dubbo warmup failed; provider is not reachable");
    }

    private static String operationName(int seq) {
        return switch (seq % 6) {
            case 0 -> "getBalance";
            case 1 -> "listAccounts";
            case 2 -> "recharge";
            case 3 -> "pay";
            case 4 -> "getByIdempotencyKey";
            case 5 -> "getByTransactionNo";
            default -> "unknown";
        };
    }

    private WriteContext writeContext(String bizNo, BizType bizType, int seq) {
        return new WriteContext(
                tenantId,
                "benchmark",
                "REQ-" + seq,
                bizNo,
                bizType,
                Instant.now());
    }

    private PostingCommands.Amount amount(String value) {
        return new PostingCommands.Amount(new BigDecimal(value), "CNY");
    }

    private static void recordSuccess(Map<String, AtomicInteger> successCounts, Map<String, List<Long>> latencies,
                                      String operation, long latencyNanos) {
        successCounts.computeIfAbsent(operation, key -> new AtomicInteger()).incrementAndGet();
        latencies.computeIfAbsent(operation, key -> Collections.synchronizedList(new ArrayList<>()))
                .add(latencyNanos / 1_000_000L);
    }

    private static void recordFailure(Map<String, AtomicInteger> failureCounts, String operation) {
        failureCounts.computeIfAbsent(operation, key -> new AtomicInteger()).incrementAndGet();
    }

    private void printReport(int totalRequests, Duration elapsed,
                             Map<String, AtomicInteger> successCounts,
                             Map<String, AtomicInteger> failureCounts,
                             Map<String, List<Long>> latencies) {
        int successes = successCounts.values().stream().mapToInt(AtomicInteger::get).sum();
        int failures = failureCounts.values().stream().mapToInt(AtomicInteger::get).sum();
        double actualTps = successes / Math.max(1.0, elapsed.toMillis() / 1000.0);
        log.info("========== Dubbo Benchmark Report ==========");
        log.info("Target TPS: {}, Duration: {}s, Planned requests: {}", targetTps, durationSeconds, totalRequests);
        log.info("Elapsed: {}s, Success: {}, Failures: {}, Actual TPS: {}",
                elapsed.toMillis() / 1000.0, successes, failures, String.format("%.2f", actualTps));
        for (String operation : List.of("getBalance", "listAccounts", "recharge", "pay",
                "getByIdempotencyKey", "getByTransactionNo")) {
            int ok = successCounts.getOrDefault(operation, new AtomicInteger()).get();
            int fail = failureCounts.getOrDefault(operation, new AtomicInteger()).get();
            List<Long> samples = latencies.getOrDefault(operation, List.of());
            log.info("{} -> success={}, failure={}, latencyMs={}",
                    operation, ok, fail, summarize(samples));
        }
        log.info("===========================================");
    }

    private static String summarize(List<Long> samples) {
        if (samples.isEmpty()) {
            return "n/a";
        }
        List<Long> sorted = samples.stream().sorted().toList();
        LongSummaryStatistics stats = sorted.stream().mapToLong(Long::longValue).summaryStatistics();
        return "avg=%d,p50=%d,p95=%d,p99=%d,max=%d".formatted(
                (long) stats.getAverage(),
                percentile(sorted, 50),
                percentile(sorted, 95),
                percentile(sorted, 99),
                stats.getMax());
    }

    private static long percentile(List<Long> sorted, int percentile) {
        int index = Math.min(sorted.size() - 1, Math.max(0, (int) Math.ceil(sorted.size() * percentile / 100.0) - 1));
        return sorted.get(index);
    }
}
