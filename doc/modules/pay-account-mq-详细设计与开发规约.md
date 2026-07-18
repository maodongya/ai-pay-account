# pay-account-mq — 详细设计与开发规约

> 版本：V1.0 | 模块：pay-account-mq | 类型：消息基础设施层

---

## 一、模块定位

| 项 | 说明 |
|----|------|
| **职责** | Topic 常量、消息体定义、Producer 封装、Consumer 基类、本地 MQ 降级 |
| **不负责** | 业务记账逻辑（委托 core） |
| **依赖** | pay-account-common、RocketMQ Spring Boot |
| **被依赖** | access、app |

---

## 二、包结构

```
com.payment.account.mq
├── AccountMqTopics.java           # Topic 常量
├── message/
│   ├── AccountCreditMessage.java
│   ├── AccountDebitMessage.java
│   └── AccountSettleOpMessage.java
├── producer/
│   └── AccountMqProducer.java
├── consumer/                      # 抽象模板，具体实现在 access
│   └── AbstractAccountConsumer.java
└── config/
    ├── AccountMqAutoConfiguration.java
    └── LocalMqConfiguration.java  # 开发环境同步派发
```

---

## 三、Topic 设计

| Topic | 生产者 | 消费者 | 说明 |
|-------|--------|--------|------|
| `account_credit_topic` | ai-pay-settle | pay-account-access | 商户清算入账 |
| `account_debit_topic` | ai-pay-settle | pay-account-access | 退款扣减 |
| `account_settle_op_topic` | ai-pay-settle | pay-account-access | 冻结/扣减/解冻 |
| `account_ledger_sync_topic` | pay-account-ledger | ERP 适配器 | 凭证同步 |

### 3.1 消息体 AccountCreditMessage

```json
{
  "bizNo": "CL20260719000001",
  "merchantId": 100001,
  "amount": 905.89,
  "platformFee": 6.00,
  "bizTime": "2026-07-19T12:00:00+08:00",
  "traceId": "abc123"
}
```

### 3.2 AccountSettleOpMessage

```json
{
  "opType": "FREEZE",
  "bizNo": "ST2026071900000001",
  "merchantId": 100001,
  "amount": 500.00
}
```

`opType`: FREEZE | DEDUCT | UNFREEZE

---

## 四、消费规约

### 4.1 幂等

- 消费端调用 `AccountTxnService`，依赖 `bizNo + bizType` 数据库幂等
- 重复消息返回成功，不抛异常（避免无限重试）

### 4.2 顺序

- 同一 `merchantId` 使用顺序消息（MessageQueue 绑定 merchantId hash）
- FREEZE 必须先于 DEDUCT/UNFREEZE

### 4.3 重试

| 异常类型 | 策略 |
|----------|------|
| BizException 余额不足 | 记录告警，进 DLQ |
| 乐观锁冲突 | 重试 3 次 |
| 系统异常 | MQ 默认重试 16 次 |

### 4.4 本地模式

开发环境 `spring.profiles.active=local-mq` 时：
- 不使用 RocketMQ，使用 Spring `ApplicationEvent` 同步派发
- 与 ai-pay-settle 的 Local MQ 模式对齐

---

## 五、Producer 规约

```java
public void sendCredit(AccountCreditMessage msg) {
    mqTemplate.convertAndSend(AccountMqTopics.ACCOUNT_CREDIT, msg);
}
```

- 消息必须带 `traceId`
- 禁止在 Producer 内做业务校验

---

## 六、开发规约

| 规则 | 说明 |
|------|------|
| 消息类 immutable | 使用 record 或 final 字段 |
| 版本兼容 | 新增字段 optional，禁止删字段 |
| Consumer 位置 | 具体 `@RocketMQMessageListener` 在 **access** 模块 |
| mq 模块 | 只放基础设施，不放 `@RestController` |

---

## 七、监控

| 指标 | 说明 |
|------|------|
| account_mq_consume_total | 消费计数 |
| account_mq_consume_fail | 失败计数 |
| account_mq_lag | 积压（生产环境） |

---

*上级文档：[00-模块体系总览.md](../00-模块体系总览.md)*
