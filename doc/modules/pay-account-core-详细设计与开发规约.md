# pay-account-core — 详细设计与开发规约

> 版本：V1.0 | 模块：pay-account-core | 类型：账户核心业务层

---

## 一、模块定位

| 项 | 说明 |
|----|------|
| **职责** | 开户编排、账务事务引擎、余额 CAS 更新、业务场景编排（充值/支付/结算） |
| **不负责** | HTTP 暴露、MQ 监听、ERP 推送、科目配置管理 UI |
| **依赖** | api、domain、ledger |
| **被依赖** | access |

**核心原则：** 所有余额变更必须经过 `PostingEngine`，禁止绕过引擎直接改 balance。

---

## 二、包结构

```
com.payment.account.core
├── config/
│   └── AccountCoreConfiguration.java
├── service/
│   ├── AccountOpenService.java       # 开户
│   ├── AccountQueryService.java      # 查询
│   └── impl/
│       └── AccountServiceImpl.java   # 实现 api 接口（门面）
├── engine/
│   ├── PostingEngine.java            # 记账引擎（核心）
│   ├── PostingContext.java
│   ├── PostingValidator.java         # 借贷平衡校验
│   └── BalanceUpdater.java           # CAS 余额更新
├── scenario/                         # 业务场景编排
│   ├── RechargeScenario.java
│   ├── PayScenario.java
│   ├── RefundScenario.java
│   ├── MerchantSettleScenario.java
│   └── WithdrawScenario.java
└── template/
    └── DefaultAccountTemplate.java   # 各 OwnerType 默认账户
```

---

## 三、PostingEngine 详细设计

### 3.1 处理流程

```mermaid
sequenceDiagram
    participant S as Scenario
    participant E as PostingEngine
    participant D as Domain Repository
    participant L as LedgerPoster

    S->>E: post(PostingContext)
    E->>E: 幂等检查 bizNo+bizType
    E->>E: 校验借贷平衡
    E->>D: BEGIN TRANSACTION
    E->>D: insert account_transaction INIT
    E->>E: 按 accountNo 排序锁余额
    loop 每条 AccountEntry
        E->>D: CAS update balance
        E->>D: insert account_entry
    end
    E->>L: post ledger entries
    E->>D: mark transaction SUCCESS
    E->>D: COMMIT
```

### 3.2 PostingContext

| 字段 | 说明 |
|------|------|
| bizNo | 外部单号 |
| bizType | BizType |
| ownerId / ownerType | 分片键 |
| totalAmount | 事务总金额 |
| accountEntries | 业务账分录列表 |
| ledgerEntries | 总账分录列表（可由 ledger 模块生成） |
| memo | 备注 |

### 3.3 并发控制

1. 同一事务涉及多个 accountNo 时，**按 accountNo 字典序**依次 CAS
2. 单账户乐观锁失败重试 **3 次**，间隔 10ms/20ms/40ms
3. 热点商户可选 Redis 锁：`lock:account:{accountNo}`

### 3.4 幂等

```java
Optional<AccountTransactionEntity> existing =
    txnRepo.findByBizNoAndType(bizNo, bizType);
if (existing.isPresent() && existing.get().status == SUCCESS) {
    return TxnResult.idempotent(existing.get().txnNo, bizNo);
}
```

---

## 四、场景编排

### 4.1 creditMerchantSettle（来自 settle）

| 步骤 | 账户 | 变动 |
|------|------|------|
| 1 | MERCHANT_SETTLE | available +amount |
| 2 | PLATFORM_FEE_INCOME | available +platformFee |
| 总账 | 见总体设计 §3.3.2 | — |

### 4.2 pay（用户余额支付）

| 步骤 | 账户 | 变动 |
|------|------|------|
| 1 | USER_WALLET | available -amount |
| 2 | MERCHANT_SETTLE | available +amount |

余额不足 → `INSUFFICIENT_BALANCE`

### 4.3 freezeForWithdraw

| 步骤 | MERCHANT_SETTLE | MERCHANT_FROZEN |
|------|---------------|-----------------|
| 冻结 | available -amount | available +amount |

---

## 五、AccountServiceImpl 职责

当前为 **门面实现**，同时实现 `AccountService` + `AccountTxnService`：

- 委托 `AccountOpenService` / `AccountQueryService` / 各 Scenario
- 不包含复杂逻辑，保持类 < 200 行

---

## 六、开发规约

### 6.1 事务

| 规则 | 说明 |
|------|------|
| `@Transactional` | 只在 engine 或 scenario 入口 |
| rollbackFor | `Exception.class` |
| 禁止 | 事务内 RPC 调用外部 HTTP |

### 6.2 异常

| 场景 | 异常 |
|------|------|
| 余额不足 | BizException(INSUFFICIENT_BALANCE) |
| 重复事务 | 返回 idempotent，不抛异常 |
| CAS 失败 3 次 | BizException(CONCURRENT_UPDATE) |
| 借贷不平 | BizException(LEDGER_UNBALANCED) |

### 6.3 日志

```java
log.info("posting success txnNo={} bizNo={} bizType={}", txnNo, bizNo, bizType);
log.warn("posting idempotent bizNo={} bizType={}", bizNo, bizType);
```

禁止 log 完整银行卡号；金额可 log。

### 6.4 测试

| 用例 | 要求 |
|------|------|
| 幂等重放 | 余额不变、txn 一条 |
| 并发 CAS | 100 线程同一账户仅一个成功或全部正确 |
| 借贷平衡 | 故意不平衡应拒绝 |

### 6.5 禁止

- 禁止 core 引入 spring-web
- 禁止 core 写 `@RestController`
- 禁止跳过 PostingEngine 直接 update balance

---

## 七、与 ledger 协作

```java
// core 编排业务账，ledger 提供分录生成
List<LedgerEntryEntity> entries = ledgerPoster.buildEntries(context);
postingEngine.post(context.withLedgerEntries(entries));
```

ledger 模块提供 `LedgerPoster` 接口，core 依赖调用。

---

*上级文档：[00-模块体系总览.md](../00-模块体系总览.md)*
