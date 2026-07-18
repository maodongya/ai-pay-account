# pay-account-api — 详细设计与开发规约

> 版本：V1.0 | 模块：pay-account-api | 类型：接口契约层

---

## 一、模块定位

| 项 | 说明 |
|----|------|
| **职责** | 对外/对内的 Service 接口定义、Request/Response DTO、校验注解 |
| **不负责** | 任何 `@Service` 实现、数据库、HTTP 映射 |
| **依赖** | pay-account-common、validation |
| **被依赖** | core、ledger、access；未来 ai-pay-settle 客户端 SDK |

**设计原则：** api 模块是模块间协作的唯一契约边界，实现类不得泄漏到 access 层之外。

---

## 二、包结构

```
com.payment.account.api
├── service/
│   ├── AccountService.java          # 开户、查询
│   ├── AccountTxnService.java       # 账务事务
│   └── LedgerService.java           # 总账、ERP
├── dto/
│   ├── AccountDTO.java
│   ├── BalanceDTO.java
│   ├── TxnResult.java
│   ├── OpenAccountRequest.java
│   ├── OpenAccountResult.java
│   ├── RechargeRequest.java         # Phase 2
│   ├── PayRequest.java
│   ├── RefundRequest.java
│   ├── SettleCreditRequest.java
│   ├── SettleFreezeRequest.java
│   ├── PostTransactionRequest.java  # 通用记账
│   └── LedgerEntryDTO.java
└── event/                           # MQ 消息体（Phase 2）
    ├── AccountCreditEvent.java
    └── AccountSettleOpEvent.java
```

---

## 三、Service 接口详细设计

### 3.1 AccountService

| 方法 | 幂等键 | 说明 |
|------|--------|------|
| `openAccount` | ownerType + ownerId | 按主体类型开通默认账户集 |
| `listAccounts` | — | 只读查询 |
| `getBalance` | — | 只读，返回 available/frozen/inTransit |

**openAccount 默认账户：**

| OwnerType | 开通 AccountType |
|-----------|------------------|
| PLATFORM | RESERVE, FEE_INCOME, MARKETING |
| MERCHANT | MERCHANT_SETTLE, MERCHANT_FROZEN |
| USER | USER_WALLET |

### 3.2 AccountTxnService

| 方法 | bizNo 来源 | BizType |
|------|------------|---------|
| `recharge` | 充值单号 | RECHARGE |
| `pay` | 支付单号 | PAY |
| `refund` | 退款单号 | REFUND |
| `creditMerchantSettle` | bill_no (CL...) | SETTLE_CREDIT |
| `freezeForWithdraw` | settle_no | SETTLE_FREEZE |
| `deductFrozen` | settle_no | SETTLE_DEDUCT |
| `unfreeze` | settle_no | SETTLE_UNFREEZE |
| `debitMerchantSettle` | bill_no | REFUND 场景 |

**返回值 TxnResult：**

| 字段 | 说明 |
|------|------|
| txnNo | 账务事务号 AC... |
| bizNo | 外部单号 |
| idempotent | true 表示重复请求已处理 |
| status | 1=SUCCESS |

### 3.3 LedgerService

| 方法 | 说明 |
|------|------|
| `isBalanced(bizDate)` | 日终试算平衡 |
| `syncToErp(bizDate)` | 批量推送凭证 |

---

## 四、DTO 设计规约

### 4.1 命名

| 类型 | 后缀 | 示例 |
|------|------|------|
| 入参 | Request | `OpenAccountRequest` |
| 出参 | DTO / Result | `BalanceDTO`, `TxnResult` |
| 列表项 | DTO | `AccountDTO` |

### 4.2 校验

- 金额字段：`@NotNull` + 业务层 `MoneyUtils.assertPositive`
- 单号：`@NotBlank`
- 枚举：使用 Java enum 类型，不用 Integer

### 4.3 序列化

- 时间字段：`LocalDateTime`，JSON 用 ISO-8601 `+08:00`
- 金额：`BigDecimal`，JSON 输出 `"100.00"` 字符串或数字（项目内统一用数字）

### 4.4 禁止

- DTO 不得包含 Entity 引用
- DTO 不得有业务方法（纯数据载体）
- 禁止在 api 模块使用 `@Entity` / `@TableName`

---

## 五、开发规约

### 5.1 接口变更

| 变更类型 | 要求 |
|----------|------|
| 新增方法 | 向后兼容，可 minor 版本 |
| 修改签名 | 必须 major 版本，同步 settle 客户端 |
| 删除方法 | 先 `@Deprecated` 一个版本周期 |

### 5.2 与 ai-pay-settle 对接

settle 侧通过依赖 `pay-account-api` jar 调用接口（当前单体进程内 Bean，未来 Dubbo）：

```java
// settle 模块依赖
<dependency>
  <groupId>com.payment.account</groupId>
  <artifactId>pay-account-api</artifactId>
</dependency>
```

### 5.3 测试

- api 模块无集成测试
- 可为 DTO 校验编写 `@ParameterizedTest`

---

## 六、Phase 2 接口扩展

| 接口 | 说明 |
|------|------|
| `AccountTxnService.transfer` | 主体间转账 |
| `AccountTxnService.adjust` | 人工调账（需审批单号） |
| `AccountService.closeAccount` | 销户（余额必须为 0） |
| `LedgerService.queryEntries` | 运营查询总账 |

---

*上级文档：[00-模块体系总览.md](../00-模块体系总览.md)*
