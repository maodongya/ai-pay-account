package com.payment.account.benchmark; // 压测运行器包

import com.payment.account.api.command.PostingCommands; // 记账命令 DTO
import com.payment.account.api.command.WriteContext; // 写操作上下文
import com.payment.account.api.dubbo.AccountDubboService; // 账户 Dubbo 接口
import com.payment.account.api.dubbo.AccountQueryDubboService; // 账户查询 Dubbo 接口
import com.payment.account.api.dubbo.PostingDubboService; // 记账 Dubbo 接口
import com.payment.account.api.dubbo.PostingResultDubboService; // 记账结果查询 Dubbo 接口
import com.payment.account.api.dubbo.RpcContractConstants; // RPC 分组与版本常量
import com.payment.account.api.query.AccountQueries; // 账户查询 DTO
import com.payment.account.api.query.LedgerQueries; // 总账查询 DTO
import com.payment.account.api.result.ApiResults.PostingResult; // 记账结果
import com.payment.account.common.enums.BizType; // 业务类型枚举
import com.payment.account.common.enums.OwnerType; // 主体类型枚举
import java.math.BigDecimal; // 金额精度类型
import java.time.Duration; // 时间间隔
import java.time.Instant; // 时间点
import java.util.ArrayList; // 可变列表
import java.util.Collections; // 集合工具
import java.util.List; // 列表接口
import java.util.LongSummaryStatistics; // 长整型统计
import java.util.Map; // 映射接口
import java.util.concurrent.ConcurrentHashMap; // 线程安全 Map
import java.util.concurrent.CountDownLatch; // 并发计数闭锁
import java.util.concurrent.Executors; // 线程池工厂
import java.util.concurrent.ScheduledExecutorService; // 定时调度线程池
import java.util.concurrent.TimeUnit; // 时间单位
import java.util.concurrent.atomic.AtomicInteger; // 原子整型计数
import java.util.concurrent.atomic.AtomicReference; // 原子引用
import org.apache.dubbo.config.annotation.DubboReference; // Dubbo 消费者引用
import org.slf4j.Logger; // 日志接口
import org.slf4j.LoggerFactory; // 日志工厂
import org.springframework.beans.factory.annotation.Value; // 注入配置值
import org.springframework.boot.CommandLineRunner; // 启动后执行
import org.springframework.context.annotation.Profile; // 按 Profile 激活
import org.springframework.stereotype.Component; // Spring 组件

@Component // 注册为 Spring Bean
@Profile("benchmark") // 仅 benchmark 配置下启用
public class DubboBenchmarkRunner implements CommandLineRunner { // 进程内 Dubbo 压测执行器
    private static final Logger log = LoggerFactory.getLogger(DubboBenchmarkRunner.class); // 类日志

    @DubboReference( // 引用账户服务（同 JVM injvm）
            group = RpcContractConstants.QUERY_GROUP, // 查询分组
            version = RpcContractConstants.VERSION, // 契约版本
            timeout = 15000, // 超时 15 秒
            retries = 0, // 不重试
            check = false, // 启动不校验提供者
            injvm = true) // 进程内调用
    private AccountDubboService accountDubboService; // 账户 Dubbo 客户端

    @DubboReference( // 引用账户查询服务
            group = RpcContractConstants.QUERY_GROUP, // 查询分组
            version = RpcContractConstants.VERSION, // 契约版本
            timeout = 15000, // 超时 15 秒
            retries = 0, // 不重试
            check = false, // 启动不校验
            injvm = true) // 进程内调用
    private AccountQueryDubboService accountQueryDubboService; // 余额等查询客户端

    @DubboReference( // 引用记账写服务
            group = RpcContractConstants.WRITE_GROUP, // 写分组
            version = RpcContractConstants.VERSION, // 契约版本
            timeout = 15000, // 超时 15 秒
            retries = 0, // 不重试
            check = false, // 启动不校验
            injvm = true) // 进程内调用
    private PostingDubboService postingDubboService; // 充值/支付客户端

    @DubboReference( // 引用记账结果查询
            group = RpcContractConstants.QUERY_GROUP, // 查询分组
            version = RpcContractConstants.VERSION, // 契约版本
            timeout = 15000, // 超时 15 秒
            retries = 0, // 不重试
            check = false, // 启动不校验
            injvm = true) // 进程内调用
    private PostingResultDubboService postingResultDubboService; // 幂等/流水查询客户端

    @Value("${benchmark.tenant-id}") // 压测租户 ID
    private String tenantId; // 租户标识

    @Value("${benchmark.user-id}") // 压测用户 ID
    private String userId; // 用户标识

    @Value("${benchmark.merchant-id}") // 压测商户 ID
    private String merchantId; // 商户标识

    @Value("${benchmark.user-wallet-account-no}") // 用户钱包账号
    private String userWalletAccountNo; // 钱包账户号

    @Value("${benchmark.target-tps}") // 目标 TPS
    private int targetTps; // 每秒请求数

    @Value("${benchmark.duration-seconds}") // 压测时长（秒）
    private int durationSeconds; // 持续时间

    @Override // 启动完成后执行
    public void run(String... args) throws Exception { // 压测主流程
        warmup(); // 预热 Dubbo 连接
        int totalRequests = targetTps * durationSeconds; // 计划总请求数
        long periodMillis = Math.max(1, 1000L / targetTps); // 请求间隔毫秒
        log.info("Starting Dubbo benchmark: {} TPS for {}s, total {} requests, period {}ms", // 打印压测参数
                targetTps, durationSeconds, totalRequests, periodMillis); // 日志占位符填充

        Map<String, AtomicInteger> successCounts = new ConcurrentHashMap<>(); // 各操作成功计数
        Map<String, AtomicInteger> failureCounts = new ConcurrentHashMap<>(); // 各操作失败计数
        Map<String, List<Long>> latencies = new ConcurrentHashMap<>(); // 各操作延迟样本（毫秒）
        AtomicReference<String> lastRechargeBizNo = new AtomicReference<>("BENCH-SEED-RECHARGE"); // 最近充值业务号
        AtomicReference<String> lastTransactionNo = new AtomicReference<>(); // 最近交易流水号
        CountDownLatch done = new CountDownLatch(totalRequests); // 等待全部任务完成
        Instant startedAt = Instant.now(); // 记录开始时间

        ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(Math.min(16, targetTps)); // 调度线程池
        for (int i = 0; i < totalRequests; i++) { // 按计划调度每个请求
            final int seq = i + 1; // 请求序号（从 1 开始）
            scheduler.schedule(() -> { // 延迟执行单次压测
                String operation = operationName(seq); // 当前操作名称
                long begin = System.nanoTime(); // 纳秒级开始时间
                try { // 执行 RPC 并统计
                    switch (seq % 6) { // 六种操作轮询
                        case 0 -> accountQueryDubboService.getBalance(new AccountQueries.BalanceQuery( // 查余额
                                tenantId, userWalletAccountNo, null, AccountQueries.Consistency.STRONG)); // 强一致读
                        case 1 -> accountDubboService.listAccounts(new AccountQueries.AccountsByOwnerQuery( // 列账户
                                tenantId, OwnerType.USER, userId, null, "CNY")); // 用户 CNY 账户
                        case 2 -> { // 充值分支
                            String bizNo = "BENCH-RCH-" + seq; // 充值业务号
                            PostingResult result = postingDubboService.recharge(new PostingCommands.RechargeCommand( // 发起充值
                                    writeContext(bizNo, BizType.RECHARGE, seq), // 写上下文
                                    userId, // 用户
                                    amount("1.00"))); // 金额 1 元
                            lastRechargeBizNo.set(bizNo); // 记录业务号供后续查询
                            lastTransactionNo.set(result.transactionNo()); // 记录交易号
                        }
                        case 3 -> postingDubboService.pay(new PostingCommands.PayCommand( // 支付
                                writeContext("BENCH-PAY-" + seq, BizType.PAY, seq), // 支付上下文
                                userId, // 付款用户
                                merchantId, // 收款商户
                                amount("0.50"))); // 金额 0.5 元
                        case 4 -> postingResultDubboService.getByIdempotencyKey( // 按幂等键查结果
                                new LedgerQueries.PostingByIdempotencyKeyQuery( // 查询对象
                                        tenantId, lastRechargeBizNo.get(), BizType.RECHARGE)); // 最近充值幂等键
                        case 5 -> { // 按交易号或幂等键查
                            String txnNo = lastTransactionNo.get(); // 取最近交易号
                            if (txnNo != null) { // 有交易号则按号查
                                postingResultDubboService.getByTransactionNo( // 按流水查
                                        new LedgerQueries.PostingByTransactionNoQuery(tenantId, txnNo)); // 交易号查询
                            } else { // 否则回退幂等键
                                postingResultDubboService.getByIdempotencyKey( // 幂等键查询
                                        new LedgerQueries.PostingByIdempotencyKeyQuery( // 查询对象
                                                tenantId, lastRechargeBizNo.get(), BizType.RECHARGE)); // 充值业务号
                            }
                        }
                        default -> throw new IllegalStateException("Unexpected value: " + seq % 6); // 不应到达
                    }
                    recordSuccess(successCounts, latencies, operation, System.nanoTime() - begin); // 记录成功与延迟
                } catch (Exception error) { // RPC 或业务异常
                    recordFailure(failureCounts, operation); // 失败计数
                    if (failureCounts.get(operation).get() <= 3) { // 每种操作最多打 3 条 warn
                        log.warn("Benchmark failure on {} (#{}): {}", operation, seq, error.getMessage()); // 失败日志
                    }
                } finally { // 无论成败
                    done.countDown(); // 完成计数减一
                }
            }, (long) seq * periodMillis, TimeUnit.MILLISECONDS); // 按序号错开调度时间
        }

        done.await(durationSeconds + 120L, TimeUnit.SECONDS); // 等待全部完成（含缓冲）
        scheduler.shutdownNow(); // 关闭调度池
        Duration elapsed = Duration.between(startedAt, Instant.now()); // 实际耗时
        printReport(totalRequests, elapsed, successCounts, failureCounts, latencies); // 输出报告
        int failures = failureCounts.values().stream().mapToInt(AtomicInteger::get).sum(); // 总失败数
        if (failures > 0) { // 有失败则非零退出
            System.exit(1); // 退出码 1
        }
        System.exit(0); // 成功退出
    }

    private void warmup() throws InterruptedException { // 预热 RPC
        log.info("Warming up Dubbo connections"); // 日志
        Thread.sleep(2000); // 等待服务就绪
        AccountQueries.BalanceQuery query = new AccountQueries.BalanceQuery( // 构造余额查询
                tenantId, userWalletAccountNo, null, AccountQueries.Consistency.STRONG); // 强一致
        for (int attempt = 1; attempt <= 5; attempt++) { // 最多 5 次
            try { // 尝试调用
                accountQueryDubboService.getBalance(query); // 查余额预热
                log.info("Warmup succeeded on attempt {}", attempt); // 成功日志
                return; // 预热完成
            } catch (Exception error) { // 失败重试
                log.warn("Warmup attempt {} failed: {}", attempt, error.getMessage()); // 警告
                Thread.sleep(1000L * attempt); // 递增退避
            }
        }
        throw new IllegalStateException("Dubbo warmup failed after 5 attempts"); // 预热失败
    }

    private static String operationName(int seq) { // 序号映射操作名
        return switch (seq % 6) { // 六种操作
            case 0 -> "getBalance"; // 查余额
            case 1 -> "listAccounts"; // 列账户
            case 2 -> "recharge"; // 充值
            case 3 -> "pay"; // 支付
            case 4 -> "getByIdempotencyKey"; // 幂等查询
            case 5 -> "getByTransactionNo"; // 流水查询
            default -> "unknown"; // 未知
        };
    }

    private WriteContext writeContext(String bizNo, BizType bizType, int seq) { // 构造写上下文
        return new WriteContext( // 写上下文 DTO
                tenantId, // 租户
                "benchmark", // 来源系统
                "REQ-" + seq, // 请求 ID
                bizNo, // 业务单号
                bizType, // 业务类型
                Instant.now()); // 业务时间
    }

    private PostingCommands.Amount amount(String value) { // 构造金额
        return new PostingCommands.Amount(new BigDecimal(value), "CNY"); // 人民币金额
    }

    private static void recordSuccess(Map<String, AtomicInteger> successCounts, Map<String, List<Long>> latencies, // 成功统计
                                      String operation, long latencyNanos) { // 操作名与纳秒延迟
        successCounts.computeIfAbsent(operation, key -> new AtomicInteger()).incrementAndGet(); // 成功 +1
        latencies.computeIfAbsent(operation, key -> Collections.synchronizedList(new ArrayList<>())) // 延迟列表
                .add(latencyNanos / 1_000_000L); // 转毫秒存入
    }

    private static void recordFailure(Map<String, AtomicInteger> failureCounts, String operation) { // 失败统计
        failureCounts.computeIfAbsent(operation, key -> new AtomicInteger()).incrementAndGet(); // 失败 +1
    }

    private void printReport(int totalRequests, Duration elapsed, // 打印压测报告
                             Map<String, AtomicInteger> successCounts, // 成功计数
                             Map<String, AtomicInteger> failureCounts, // 失败计数
                             Map<String, List<Long>> latencies) { // 延迟样本
        int successes = successCounts.values().stream().mapToInt(AtomicInteger::get).sum(); // 总成功
        int failures = failureCounts.values().stream().mapToInt(AtomicInteger::get).sum(); // 总失败
        double actualTps = successes / Math.max(1.0, elapsed.toMillis() / 1000.0); // 实际 TPS
        log.info("========== Dubbo Benchmark Report =========="); // 报告头
        log.info("Target TPS: {}, Duration: {}s, Planned requests: {}", targetTps, durationSeconds, totalRequests); // 目标参数
        log.info("Elapsed: {}s, Success: {}, Failures: {}, Actual TPS: {}", // 实际结果
                elapsed.toMillis() / 1000.0, successes, failures, String.format("%.2f", actualTps)); // 格式化 TPS
        for (String operation : List.of("getBalance", "listAccounts", "recharge", "pay", // 六种操作
                "getByIdempotencyKey", "getByTransactionNo")) { // 幂等与流水
            int ok = successCounts.getOrDefault(operation, new AtomicInteger()).get(); // 该操作成功数
            int fail = failureCounts.getOrDefault(operation, new AtomicInteger()).get(); // 该操作失败数
            List<Long> samples = latencies.getOrDefault(operation, List.of()); // 延迟样本
            log.info("{} -> success={}, failure={}, latencyMs={}", // 单行汇总
                    operation, ok, fail, summarize(samples)); // 含分位延迟
        }
        log.info("==========================================="); // 报告尾
    }

    private static String summarize(List<Long> samples) { // 延迟分位摘要
        if (samples.isEmpty()) { // 无样本
            return "n/a"; // 不可用
        }
        List<Long> sorted = samples.stream().sorted().toList(); // 排序样本
        LongSummaryStatistics stats = sorted.stream().mapToLong(Long::longValue).summaryStatistics(); // 基础统计
        return "avg=%d,p50=%d,p95=%d,p99=%d,max=%d".formatted( // 格式化字符串
                (long) stats.getAverage(), // 平均
                percentile(sorted, 50), // P50
                percentile(sorted, 95), // P95
                percentile(sorted, 99), // P99
                stats.getMax()); // 最大
    }

    private static long percentile(List<Long> sorted, int percentile) { // 计算分位数
        int index = Math.min(sorted.size() - 1, Math.max(0, (int) Math.ceil(sorted.size() * percentile / 100.0) - 1)); // 索引
        return sorted.get(index); // 取值
    }
}
