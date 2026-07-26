# MQ 入账设计

> 文档定位：`ai-pay-account` 提供 **MQ 异步入账** 能力的接口与实现设计。  
> 关联文档：[`ai账务系统设计.md`](./ai账务系统设计.md)、[`记账方式.md`](./记账方式.md)、`ai-pay-settle/docs/清算系统接入账务系统.md`  
> 状态：设计文档（`pay-account-mq` 当前仅有 Topic 常量骨架，Consumer/Producer 待实现）  
> 日期：2026-07-27

---

## 1. 设计背景

### 1.1 为什么需要 MQ 入账

当前 `ai-pay-account` 已提供 Dubbo 同步过账接口（`PostingDubboService`），清算系统通过 `AccountPostingClient` + 本地 `account_posting_outbox` + `AccountPostingDispatchJob` 异步 **调用 Dubbo** 完成入账。

该模式可用，但存在以下局限：

| 问题 | 说明 |
|------|------|
| 账务成为清算 Outbox Job 的硬依赖 | Job 轮询 Dubbo，账务抖动直接转化为 Outbox 积压 |
| 多上游接入成本高 | 每个上游都要实现 Dubbo Consumer + Outbox Job |
| 峰值削峰能力弱 | Dubbo 同步调用无法天然缓冲清分高峰 |
| 协议不统一 | 清算 Outbox 存 JSON，账务侧无标准 MQ 契约 |

**MQ 入账** 的目标：账务系统作为 **MQ Consumer** 订阅标准入账命令 Topic，在内部仍调用同一个 `PostingEngine`，对外提供与 Dubbo **语义等价** 的异步入账能力。

### 1.2 设计原则

1. **一套记账内核**：MQ 与 Dubbo 最终都调用 `PostingService` / `PostingEngine`，禁止 MQ 旁路写库。
2. **幂等键不变**：`tenantId + bizNo + bizType` 是跨通道唯一幂等键；MQ `messageId` 仅用于投递去重。
3. **路径分级**：可延迟入账走 MQ；占款/出款（冻结/扣减/解冻）**禁止**走 MQ，必须 Dubbo 同步。
4. **至少一次投递 + Inbox 幂等**：MQ 重复、乱序、重投不能产生重复账。
5. **结果可追**：入账成功后通过 Outbox 发布 `account-posting-result`，上游可订阅或 Dubbo 查幂等。

### 1.3 与清算系统的关系

```
┌─────────────────────────────────────────────────────────────────┐
│  ai-pay-settle（清算）                                            │
│                                                                 │
│  路径 A（可延迟）                     路径 B/C（强一致，不走 MQ）    │
│  split_detail + posting_outbox  ──►  或改投 MQ                    │
│         │                              freeze/deduct/unfreeze   │
│         │ Dubbo（现状）                     │ Dubbo 同步          │
│         └──────────────┬───────────────────┘                    │
└────────────────────────┼────────────────────────────────────────┘
                         │
            ┌────────────┴────────────┐
            │  account-posting-command │  ◄── 目标：清算直接发 MQ
            └────────────┬────────────┘
                         ▼
┌─────────────────────────────────────────────────────────────────┐
│  ai-pay-account（账务）                                           │
│  PostingCommandConsumer → PostingMqService → PostingEngine      │
│       ↓ 同事务                                                    │
│  inbox_message + account_transaction + outbox_event               │
│       ↓ 异步                                                      │
│  account-posting-result ──► 清算 / 对账 / 监控                      │
└─────────────────────────────────────────────────────────────────┘
```

演进策略：

| 阶段 | 清算侧 | 账务侧 |
|------|--------|--------|
| **Phase 0（现状）** | Outbox → Dubbo | 仅 Dubbo Provider |
| **Phase 1** | Outbox → Dubbo（不变） | 实现 MQ Consumer，联调验证 |
| **Phase 2** | Outbox 改发 MQ | Consumer 生产就绪 |
| **Phase 3** | 新上游直接发 MQ | 双通道（MQ + Dubbo）并存 |

---

## 2. Topic 与 Consumer Group

### 2.1 Topic 定义

沿用 `pay-account-mq/AccountTopics.java` 常量：

| Topic | 方向 | 用途 |
|-------|------|------|
| `account-posting-command` | 入站 | 上游发送入账命令 |
| `account-posting-result` | 出站 | 账务发布入账结果（Outbox 驱动） |
| `account-ledger-sync` | 出站 | 总账同步 ERP（后续） |
| `account-reconciliation` | 出站 | 对账事件（后续） |

### 2.2 Tag 规划（`account-posting-command`）

| Tag | 对应 BizType | 允许 MQ | 说明 |
|-----|--------------|---------|------|
| `SETTLE_CREDIT` | `SETTLE_CREDIT` | ✅ | 清分商户入账 |
| `SETTLE_DEBIT` | `SETTLE_DEBIT` | ✅ | 退款扣减 / 冲销 |
| `FEE_INCOME` | `FEE_INCOME` | ✅ | 独立手续费入账（扩展） |
| `CLEARANCE_POST` | 新类型或 `SETTLE_CREDIT` | ✅ | 整单清分多主体入账（P0.5） |
| `UNIFIED_POST` | 按 eventType | ✅ | 统一事件驱动过账 |
| `RECHARGE` | `RECHARGE` | ⚠️ 可选 | 渠道充值通知（若上游无 Dubbo） |
| `PAY` | `PAY` | ⚠️ 可选 | 一般仍走 Dubbo |
| `SETTLE_FREEZE` | `SETTLE_FREEZE` | ❌ | **禁止 MQ**，必须同步 |
| `SETTLE_DEDUCT` | `SETTLE_DEDUCT` | ❌ | **禁止 MQ** |
| `SETTLE_UNFREEZE` | `SETTLE_UNFREEZE` | ❌ | **禁止 MQ** |

Consumer 收到禁止 Tag 时：**拒收 + 告警**，消息进入 `%DLQ%pay-account-posting-consumer`。

### 2.3 Consumer Group

```yaml
rocketmq:
  consumer:
    posting-command:
      group: pay-account-posting-consumer
      topic: account-posting-command
      consume-mode: CONCURRENTLY          # 默认并发；热点账户可改 ORDERLY
      max-reconsume-times: 16
```

### 2.4 分区键（Message Key / Sharding Key）

```
shardingKey = tenantId + ":" + bizNo
```

- 同一 `bizNo` 的多条命令（如先 CREDIT 后 DEBIT）由上游保证顺序或拆成不同 `bizNo`。
- 同一幂等键的消息必须路由到同一队列，便于顺序消费可选方案。

---

## 3. 消息协议

### 3.1 命令信封 `PostingCommandEnvelope`

MQ 消息体统一采用信封 + 载荷，版本化演进：

```json
{
  "schemaVersion": "1.0",
  "messageId": "MSG20260727120000001",
  "commandType": "SETTLE_CREDIT",
  "traceId": "trace-abc-123",
  "sentAt": "2026-07-27T12:00:00.000Z",
  "context": {
    "tenantId": "TENANT_DEMO",
    "callerId": "ai-pay-settle",
    "requestId": "req-uuid-001",
    "bizNo": "CL202607271200001",
    "bizType": "SETTLE_CREDIT",
    "occurredAt": "2026-07-27T11:59:58.000Z"
  },
  "payload": { }
}
```

| 字段 | 必填 | 说明 |
|------|------|------|
| `schemaVersion` | ✅ | 协议版本，当前 `1.0` |
| `messageId` | ✅ | MQ 消息唯一 ID，用于 Inbox 投递去重 |
| `commandType` | ✅ | 命令类型，决定 `payload` 结构 |
| `traceId` | ✅ | 链路追踪，写入 MDC |
| `context` | ✅ | 对应 `WriteContext`，幂等键来源 |
| `payload` | ✅ | 命令专有字段 |

**约束：**

- `context.bizType` 必须与 `commandType` 映射一致。
- `messageId` 每次投递可不同；**账务幂等只看 `context` 三键**。
- 禁止在 Headers 里放未签名的金额；金额必须在 `payload` 内。

### 3.2 命令类型与 Payload

#### 3.2.1 `SETTLE_CREDIT` — 商户清分入账

对应 `PostingCommands.MerchantSettleCommand`：

```json
{
  "commandType": "SETTLE_CREDIT",
  "context": {
    "tenantId": "TENANT_DEMO",
    "callerId": "ai-pay-settle",
    "requestId": "req-001",
    "bizNo": "CL202607271200001",
    "bizType": "SETTLE_CREDIT",
    "occurredAt": "2026-07-27T11:59:58.000Z"
  },
  "payload": {
    "merchantId": "10001",
    "settlementAmount": { "value": "905.89", "currency": "CNY" },
    "platformFee": { "value": "6.00", "currency": "CNY" },
    "settlementBatchNo": "BATCH20260727",
    "tradeAmount": "1000.00",
    "billNo": "CL202607271200001",
    "lines": []
  }
}
```

**金额语义（与清算文档对齐）：**

- `settlementAmount` = `merchantIncome`（商户净入账，> 0）
- `platformFee` = 平台手续费（≥ 0）
- **禁止**把 `tradeAmount` 传给 `settlementAmount`

#### 3.2.2 `SETTLE_DEBIT` — 退款扣减

对应 `PostingCommands.MerchantDebitCommand`：

```json
{
  "commandType": "SETTLE_DEBIT",
  "payload": {
    "merchantId": "10001",
    "amount": { "value": "100.00", "currency": "CNY" },
    "reason": "REFUND",
    "originalBillNo": "CL202607201000001"
  }
}
```

#### 3.2.3 `CLEARANCE_POST` — 整单清分（推荐扩展）

一笔清分一次过账，与 `split_detail` 对齐：

```json
{
  "commandType": "CLEARANCE_POST",
  "context": {
    "bizNo": "CL202607271200001",
    "bizType": "SETTLE_CREDIT"
  },
  "payload": {
    "merchantId": "10001",
    "tradeAmount": { "value": "1000.00", "currency": "CNY" },
    "accountingDate": "2026-07-27",
    "lines": [
      { "partyType": "MERCHANT", "partyId": "10001", "amount": "905.89", "direction": "CREDIT" },
      { "partyType": "PLATFORM", "partyId": "PLATFORM", "amount": "6.00", "direction": "CREDIT" },
      { "partyType": "AGENT_L1", "partyId": "2001", "amount": "88.11", "direction": "CREDIT" }
    ],
    "balanceCheck": {
      "totalCredit": "1000.00",
      "totalDebit": "1000.00"
    }
  }
}
```

账务在一笔 `PostingEngine` 事务内完成多主体入账，并校验 `Σ lines = tradeAmount`。

#### 3.2.4 `UNIFIED_POST` — 统一事件过账

对应 `PostingCommands.UnifiedPostingCommand`：

```json
{
  "commandType": "UNIFIED_POST",
  "payload": {
    "eventType": "SETTLEMENT_CREDITED",
    "subjectId": "10001",
    "counterpartySubjectId": "PLATFORM",
    "amount": { "value": "905.89", "currency": "CNY" },
    "accountingDate": "2026-07-27",
    "productCode": "POS",
    "channelCode": "WECHAT",
    "dimensions": { "billNo": "CL..." }
  }
}
```

### 3.3 结果信封 `PostingResultEnvelope`

入账完成后，由 `outbox_event` 异步发布至 `account-posting-result`：

```json
{
  "schemaVersion": "1.0",
  "eventId": "EVT20260727120000001",
  "messageId": "MSG20260727120000001",
  "traceId": "trace-abc-123",
  "occurredAt": "2026-07-27T12:00:01.000Z",
  "context": {
    "tenantId": "TENANT_DEMO",
    "bizNo": "CL202607271200001",
    "bizType": "SETTLE_CREDIT"
  },
  "result": {
    "requestId": "req-001",
    "transactionNo": "TX20260727120000001",
    "status": "SUCCEEDED",
    "idempotent": false,
    "voucherNos": ["V20260727120000001"],
    "accountingDate": "2026-07-27",
    "errorCode": null,
    "errorMessage": null,
    "retryable": false,
    "processedAt": "2026-07-27T12:00:01.000Z"
  }
}
```

Tag = `result.context.bizType`（如 `SETTLE_CREDIT`）。

---

## 4. 账务侧接口设计

### 4.1 模块职责（`pay-account-mq`）

```
pay-account-mq/
├── topic/
│   └── AccountTopics.java              # 已有
├── message/
│   ├── PostingCommandEnvelope.java     # 命令信封
│   ├── PostingResultEnvelope.java      # 结果信封
│   └── PostingCommandType.java         # 命令类型枚举
├── consumer/
│   └── PostingCommandConsumer.java     # RocketMQ 监听器
├── converter/
│   └── PostingMessageConverter.java    # Envelope → API Command
├── service/
│   ├── PostingMqService.java           # MQ 入账应用服务（接口）
│   └── PostingMqServiceImpl.java        # 实现：Inbox + 调用 PostingService
├── idempotency/
│   └── InboxMessageRepository.java     # inbox_message 持久化
├── producer/
│   └── PostingResultPublisher.java     # Outbox → account-posting-result
└── config/
    └── AccountRocketMqConfiguration.java
```

### 4.2 核心服务接口

```java
/**
 * MQ 入账应用服务 — 与 Dubbo PostingDubboService 语义等价。
 * Consumer 只做协议适配，业务逻辑在此服务与 PostingService 完成。
 */
public interface PostingMqService {

    /**
     * 接收并入账一条 MQ 命令。
     *
     * @param envelope  已反序列化并校验的命令信封
     * @return 过账结果（成功/幂等命中/明确失败）
     * @throws BizException 不可重试的业务失败（Consumer 不重投）
     */
    PostingResult accept(PostingCommandEnvelope envelope);
}
```

### 4.3 Consumer 监听方法

```java
/**
 * RocketMQ 入账命令消费者。
 * 职责：反序列化、基础校验、调用 PostingMqService，不直接调用 PostingEngine。
 */
@RocketMQMessageListener(
        topic = AccountTopics.POSTING_COMMAND,
        consumerGroup = "pay-account-posting-consumer",
        consumeMode = ConsumeMode.CONCURRENTLY)
public class PostingCommandConsumer implements RocketMQListener<String> {

    @Override
    public void onMessage(String body) {
        PostingCommandEnvelope envelope = parseAndValidate(body);
        try {
            postingMqService.accept(envelope);
        } catch (NonRetryablePostingException e) {
            // 明确失败：记录 Inbox FAILED，不抛出让 Broker 停止重投
            inboxService.markFailed(envelope.messageId(), e);
        }
        // 可重试异常：抛出让 Broker 重投
    }
}
```

### 4.4 命令路由 — `PostingMessageConverter`

将 MQ 信封转换为已有 API Command，**复用 Dubbo 同款 DTO**：

| commandType | 转换目标 | PostingService 方法 |
|-------------|----------|---------------------|
| `SETTLE_CREDIT` | `MerchantSettleCommand` | `settleMerchant` |
| `SETTLE_DEBIT` | `MerchantDebitCommand` | `debitMerchantSettlement` |
| `CLEARANCE_POST` | `ClearancePostingCommand`（待扩展） | `postClearance`（待实现） |
| `UNIFIED_POST` | `UnifiedPostingCommand` | `post` |
| `RECHARGE` | `RechargeCommand` | `recharge` |
| `PAY` | `PayCommand` | `pay` |
| `SETTLE_FREEZE` / `DEDUCT` / `UNFREEZE` | — | **拒绝，抛 NonRetryablePostingException** |

```java
public final class PostingMessageConverter {

    public static Object toCommand(PostingCommandEnvelope envelope) {
        return switch (envelope.commandType()) {
            case SETTLE_CREDIT -> toMerchantSettle(envelope);
            case SETTLE_DEBIT -> toMerchantDebit(envelope);
            case UNIFIED_POST -> toUnifiedPost(envelope);
            case SETTLE_FREEZE, SETTLE_DEDUCT, SETTLE_UNFREEZE ->
                    throw new NonRetryablePostingException("ACC-4221",
                            "sync-only command rejected on MQ channel");
            default -> throw new NonRetryablePostingException("ACC-4220",
                    "unsupported commandType: " + envelope.commandType());
        };
    }
}
```

### 4.5 `PostingMqServiceImpl` 处理流程

```java
@Service
public class PostingMqServiceImpl implements PostingMqService {

    @Transactional(rollbackFor = Exception.class)
    public PostingResult accept(PostingCommandEnvelope envelope) {
        // 1. Inbox 投递去重（messageId）
        inboxRepository.tryInsert(envelope.messageId(), envelope);

        // 2. 校验 callerId 白名单、schemaVersion、commandType 与 bizType 一致
        validate(envelope);

        // 3. 转换为 API Command
        Object command = PostingMessageConverter.toCommand(envelope);

        // 4. 调用 PostingService（与 Dubbo Provider 相同路径）
        PostingResult result = dispatch(command);

        // 5. 写入 Outbox（发布 account-posting-result）
        outboxRepository.insertPostingResult(envelope, result);

        // 6. 标记 Inbox SUCCESS
        inboxRepository.markSuccess(envelope.messageId(), result.transactionNo());

        return result;
    }
}
```

**与 Dubbo 路径对比：**

```
Dubbo:  PostingDubboServiceImpl → PostingServiceImpl → PostingEngine
MQ:     PostingCommandConsumer → PostingMqServiceImpl → PostingServiceImpl → PostingEngine
                                              ↑
                                    额外：inbox_message + outbox_event
```

---

## 5. 幂等与一致性

### 5.1 双层幂等

| 层级 | 键 | 作用 |
|------|-----|------|
| **Inbox** | `messageId` | 防止 MQ 重复投递重复处理 |
| **账务** | `tenantId + bizNo + bizType` | 防止业务重复入账（与 Dubbo 共用） |

处理顺序：

1. Inbox 插入 `messageId`（唯一索引），冲突则跳过或查已有结果。
2. `PostingEngine` 内 `account_transaction` 唯一键校验。
3. 相同幂等键 + 相同 digest → 返回 `idempotent=true`。
4. 相同幂等键 + 不同 digest → `ACC-4003`，Inbox 标 FAILED，不重投。

### 5.2 事务边界

单个 MQ 消息的处理在一个本地事务内：

```
BEGIN
  INSERT inbox_message (RECEIVED)
  INSERT/UPDATE account_transaction ... account_entry ... ledger_entry ... account_balance
  INSERT outbox_event (NEW, topic=account-posting-result)
  UPDATE inbox_message (SUCCESS)
COMMIT
-- 事务外：OutboxPublishJob 发送 MQ 结果
```

### 5.3 消费失败分类

| 类型 | 示例 | Consumer 行为 |
|------|------|---------------|
| **不可重试** | 参数非法、规则未实现、余额不足、同键不同摘要 | 记 Inbox FAILED，ACK 消息，告警 |
| **可重试** | DB 死锁、CAS 超限、短暂连接失败 | 抛异常，Broker 重投（指数退避） |
| **已成功幂等** | 重复 bizKey | 正常 ACK，发结果 Outbox（可选跳过） |

### 5.4 与 Dubbo 双通道并存

同一 `(tenantId, bizNo, bizType)` 无论走 Dubbo 还是 MQ，**只能产生一套账**：

- 先 Dubbo 成功 → 后 MQ 到达 → 幂等返回，不重复入账。
- 先 MQ 成功 → 后 Dubbo 到达 → 同上。
- 禁止上游对同一 bizKey 同时发 Dubbo 和 MQ。

---

## 6. 时序图

### 6.1 清分入账（MQ 路径）

```mermaid
sequenceDiagram
    participant Split as pay-split
    participant MQ as RocketMQ
    participant C as PostingCommandConsumer
    participant S as PostingMqService
    participant E as PostingEngine
    participant DB as MySQL
    participant O as OutboxPublishJob
    participant R as account-posting-result

    Split->>MQ: send SETTLE_CREDIT<br/>(account-posting-command)
    MQ->>C: push message
    C->>S: accept(envelope)
    S->>DB: inbox INSERT (messageId)
    S->>E: settleMerchant(command)
    E->>DB: transaction + entry + ledger + balance
    S->>DB: outbox INSERT (result)
    S->>DB: inbox SUCCESS
    Note over C,S: 事务提交
    O->>DB: scan outbox NEW
    O->>R: publish PostingResultEnvelope
    Note over Split,R: 清算可订阅 result 推进 ACCOUNT_POSTED
```

### 6.2 消费失败与重试

```mermaid
sequenceDiagram
    participant MQ as RocketMQ
    participant C as Consumer
    participant S as PostingMqService
    participant DLQ as Dead Letter Queue

    MQ->>C: message (attempt 1)
    C->>S: accept()
    S-->>C: BizException(retryable=true)
    C-->>MQ: RECONSUME_LATER
    MQ->>C: message (attempt N)
    C->>S: accept()
    S-->>C: NonRetryablePostingException
    C->>C: inbox FAILED
    C-->>MQ: ACK
    Note over MQ,DLQ: 超过 maxReconsumeTimes → DLQ
```

---

## 7. 配置

### 7.1 `application-mq.yml`（新增 Profile）

```yaml
spring:
  profiles: mq

rocketmq:
  name-server: ${ROCKETMQ_NAMESRV:127.0.0.1:9877}
  producer:
    group: pay-account-producer
    send-message-timeout: 3000
    retry-times-when-send-failed: 2
  consumer:
    posting-command:
      enabled: true
      group: pay-account-posting-consumer
      topic: account-posting-command
      consume-thread-min: 4
      consume-thread-max: 16
      max-reconsume-times: 16

pay:
  account:
    mq:
      enabled: true
      caller-whitelist:
        - ai-pay-settle
        - ai-pay-channel
      reject-sync-only-on-mq: true    # 冻结/扣减/解冻拒收
      inbox-retention-days: 90
      outbox-batch-size: 100
      outbox-scan-interval-ms: 1000
```

### 7.2 启动 Profile

```bash
# 同时启用 Dubbo + MQ Consumer
SPRING_PROFILES_ACTIVE=mysql,mq java -jar pay-account-app.jar
```

---

## 8. 上游接入指南（清算改造要点）

### 8.1 从 Dubbo Outbox 迁移到 MQ

**现状（`AccountPostingDispatchJob`）：**

```
account_posting_outbox → Dubbo settleMerchant → 更新 outbox status
```

**目标：**

```
account_posting_outbox → RocketMQ send(account-posting-command) → 删除或保留 outbox 作发送记录
```

清算侧重构 `AccountPostingDispatchJob`：

```java
// 伪代码
for (AccountPostingOutboxEntity item : pending) {
    PostingCommandEnvelope envelope = buildEnvelope(item);
    rocketMqTemplate.syncSend(
            AccountTopics.POSTING_COMMAND + ":" + item.bizType,
            envelope,
            envelope.context().bizNo());  // sharding key
    outboxRepository.markSent(item.id);
}
```

### 8.2 结果消费（清算侧，可选）

```java
@RocketMQMessageListener(topic = "account-posting-result", group = "pay-settle-posting-result")
public class AccountPostingResultConsumer implements RocketMQListener<String> {
    @Override
    public void onMessage(String body) {
        PostingResultEnvelope result = parse(body);
        if (result.result().status() == SUCCEEDED) {
            clearanceTaskRepository.markAccountPosted(result.context().bizNo(), result.result().transactionNo());
        }
    }
}
```

若清算不订阅结果 Topic，仍可通过 Dubbo `PostingResultDubboService.getByIdempotencyKey` 查询。

---

## 9. 监控与告警

| 指标 | 说明 |
|------|------|
| `account_mq_command_total{commandType,result}` | 命令处理量 |
| `account_mq_command_duration_seconds` | 处理耗时 |
| `account_mq_inbox_duplicate_total` | messageId 重复命中 |
| `account_mq_idempotent_hit_total` | bizKey 幂等命中 |
| `account_mq_reject_sync_only_total` | 误发同步命令到 MQ |
| `account_mq_consumer_lag` | 消费积压 |
| `account_outbox_pending_count` | 结果未发布数 |

告警：

- Consumer Lag > 10000 或最老消息 > 5min
- Inbox FAILED 持续增长
- 同键不同摘要冲突（ACC-4003）
- Outbox 超过 1min 未发布

---

## 10. 实施路线

### Phase 1 — 骨架（1～2 周）

- [ ] `PostingCommandEnvelope` / `PostingResultEnvelope` / `PostingCommandType`
- [ ] `PostingMessageConverter`（SETTLE_CREDIT、SETTLE_DEBIT）
- [ ] `PostingMqService` + `PostingCommandConsumer`
- [ ] `inbox_message` 表 + Repository
- [ ] 联调：手工发 MQ → 验证入账 + 幂等

### Phase 2 — 结果闭环（1 周）

- [ ] 入账成功写 `outbox_event`
- [ ] `PostingResultPublisher` / `OutboxPublishJob`
- [ ] 发布 `account-posting-result`
- [ ] 清算侧可选 Result Consumer

### Phase 3 — 生产切换（与清算协同）

- [ ] 清算 `AccountPostingDispatchJob` 改发 MQ
- [ ] 双通道灰度（部分 billNo 走 MQ）
- [ ] 监控 + 对账验证
- [ ] 全量切换，Dubbo 保留作降级

### Phase 4 — 扩展

- [ ] `CLEARANCE_POST` 整单清分命令 + `postClearance` 实现
- [ ] 代理/合伙人多主体 lines
- [ ] ORDERLY 消费 + 热点账户分区

---

## 11. 验收清单

- [ ] MQ 与 Dubbo 对同一 bizKey 只产生一套账
- [ ] MQ 重复投递 10 次只入账 1 次
- [ ] SETTLE_FREEZE 发到 MQ 被拒收，不进 PostingEngine
- [ ] 入账成功 → outbox → result Topic 可消费
- [ ] 失败分类正确：不可重试不进 DLQ 无限循环
- [ ] traceId 从 MQ Headers 贯通到 PostingEngine 日志
- [ ] 压测：10 TPS MQ 入账 × 10min，成功率 ≥ 99.9%，借贷平衡

---

## 12. 附录

### A. 命令类型枚举

```java
public enum PostingCommandType {
    SETTLE_CREDIT(true),
    SETTLE_DEBIT(true),
    FEE_INCOME(true),
    CLEARANCE_POST(true),
    UNIFIED_POST(true),
    RECHARGE(true),
    PAY(true),
    REFUND(true),
    SETTLE_FREEZE(false),   // sync-only
    SETTLE_DEDUCT(false),
    SETTLE_UNFREEZE(false);

    private final boolean mqAllowed;
}
```

### B. inbox_message 表（示意）

```sql
CREATE TABLE inbox_message (
  id              BIGINT PRIMARY KEY AUTO_INCREMENT,
  tenant_id       VARCHAR(64)  NOT NULL,
  message_id      VARCHAR(128) NOT NULL,
  topic           VARCHAR(128) NOT NULL,
  tag             VARCHAR(64)  NULL,
  business_key    VARCHAR(256) NOT NULL COMMENT 'tenantId:bizNo:bizType',
  payload_digest  VARCHAR(64)  NOT NULL,
  status          VARCHAR(16)  NOT NULL COMMENT 'RECEIVED/SUCCESS/FAILED',
  transaction_no  VARCHAR(64)  NULL,
  last_error      VARCHAR(512) NULL,
  created_at      DATETIME(3)  NOT NULL,
  updated_at      DATETIME(3)  NOT NULL,
  UNIQUE KEY uk_message_id (message_id),
  KEY idx_business_key (tenant_id, business_key),
  KEY idx_status_created (status, created_at)
);
```

### C. 关键代码索引（现状）

| 组件 | 路径 |
|------|------|
| Topic 常量 | `pay-account-mq/.../AccountTopics.java` |
| 事件信封（通用） | `pay-account-mq/.../AccountEventEnvelope.java` |
| Dubbo 过账契约 | `pay-account-api/.../PostingDubboService.java` |
| 过账命令 DTO | `pay-account-api/.../PostingCommands.java` |
| 幂等上下文 | `pay-account-api/.../WriteContext.java` |
| 过账引擎 | `pay-account-core/.../PostingEngine.java` |
| Outbox 实体 | `pay-account-domain/.../OutboxEventEntity.java` |
| 清算 Dubbo 适配 | `ai-pay-settle/.../AccountPostingClient.java` |
| 清算 Outbox Job | `ai-pay-settle/.../AccountPostingDispatchJob.java` |
