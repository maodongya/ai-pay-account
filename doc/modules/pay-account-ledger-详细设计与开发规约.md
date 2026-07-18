# pay-account-ledger — 详细设计与开发规约

> 版本：V1.0 | 模块：pay-account-ledger | 类型：总账与业财层

---

## 一、模块定位

| 项 | 说明 |
|----|------|
| **职责** | 复式总账分录生成、科目管理、试算平衡、ERP 凭证同步 |
| **不负责** | 余额 CAS（由 core 完成）、HTTP 接入 |
| **依赖** | api、domain |
| **被依赖** | core、access |

**设计原则：** 业务账（account_entry）与总账（ledger_entry）在同一数据库事务内写入，由 core 的 PostingEngine 协调。

---

## 二、包结构

```
com.payment.account.ledger
├── config/
│   └── LedgerConfiguration.java
├── service/
│   ├── LedgerService.java          # 实现 api
│   ├── LedgerPoster.java           # 分录生成器
│   ├── SubjectMappingService.java  # 科目映射
│   └── impl/
│       ├── LedgerServiceImpl.java
│       └── LedgerPosterImpl.java
├── erp/
│   ├── ErpSyncJob.java
│   └── ErpVoucherClient.java
└── reconcile/
    └── TrialBalanceService.java
```

---

## 三、科目与映射

### 3.1 内置科目（subject 表）

| subject_code | subject_name | subject_type |
|--------------|--------------|--------------|
| 1002 | 银行存款-备付金 | 1 资产 |
| 2001 | 预收账款-用户 | 2 负债 |
| 2201 | 应付账款-商户 | 2 负债 |
| 6001 | 手续费收入 | 3 损益 |
| 6401 | 营销费用 | 3 损益 |

### 3.2 subject_account_mapping

| account_type | subject_code | direction（余额增加） |
|--------------|--------------|----------------------|
| MERCHANT_SETTLE(201) | 2201 | CREDIT |
| USER_WALLET(301) | 2001 | CREDIT |
| PLATFORM_FEE_INCOME(102) | 6001 | CREDIT |

---

## 四、LedgerPoster 分录生成

### 4.1 输入输出

```java
public interface LedgerPoster {
    List<LedgerEntryEntity> buildEntries(PostingContext context);
    void validateBalanced(List<LedgerEntryEntity> entries);
}
```

### 4.2 场景映射（与总体设计 §3.3 对齐）

| BizType | 借方 | 贷方 |
|---------|------|------|
| RECHARGE | 1002 | 2001 |
| PAY | 2001 | 2201 |
| SETTLE_CREDIT | 1002 | 2201 + 6001 拆分 |
| SETTLE_DEDUCT | 2201 | 1002 |

### 4.3 校验规则

```
sum(DEBIT) == sum(CREDIT)
每条 amount > 0
至少 2 条分录
```

---

## 五、ERP 同步

### 5.1 流程

```mermaid
flowchart LR
    A[LedgerSyncJob 每5分钟] --> B[扫描 sync_status=0]
    B --> C[打包 batchNo]
    C --> D[POST ERP /api/v1/voucher/batch]
    D --> E[mark sync_status=1]
    D -->|失败| F[retry_count++]
    F -->|>=5| G[告警]
```

### 5.2 报文

见总体设计 §5.2 ERP 推送报文。

### 5.3 幂等

HTTP Header: `Idempotency-Key: {batchNo}`

---

## 六、试算平衡 TrialBalanceService

```java
public TrialBalanceResult trialBalance(LocalDate bizDate) {
    BigDecimal debit = ledgerRepo.sumDebit(bizDate);
    BigDecimal credit = ledgerRepo.sumCredit(bizDate);
    return new TrialBalanceResult(debit, credit, debit.compareTo(credit) == 0);
}
```

日终 Job：`06:00` 执行，不平则 P0 告警。

---

## 七、开发规约

### 7.1 模块边界

| 允许 | 禁止 |
|------|------|
| 读取 subject 配置 | 修改 account_balance |
| 生成 ledger_entry | 在 ledger 内开独立事务写业务账 |
| 调用 domain LedgerEntryRepository | 依赖 access 模块 |

### 7.2 事务

- `LedgerPoster.buildEntries` **无事务**（纯计算）
- 写入 ledger_entry 在 core 的 PostingEngine 同一事务内

### 7.3 扩展

新增 BizType 时：
1. 在 `LedgerPosterImpl` 增加分支
2. 更新 subject_mapping 数据
3. 补充试算平衡测试用例

### 7.4 测试

| 用例 | 断言 |
|------|------|
| 充值分录 | 借 1002 = 贷 2001 |
| 支付分录 | 借贷相等 |
| 不平衡输入 | validateBalanced 抛异常 |

---

*上级文档：[00-模块体系总览.md](../00-模块体系总览.md)*
