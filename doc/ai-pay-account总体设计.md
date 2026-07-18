# ai-pay-account 账户账务支付系统 — 总体设计

> 版本：V1.0 | 日期：2026-07-19 | 类型：架构 / 业务 / 评审交付  
> 项目：统一账户账务中心（Account & Ledger Platform）

**关联系统：** [ai-pay-settle](../ai-pay-settle/docs/整体技术文档.md)（清算结算平台）

---

## 第1章 项目概述

### 1.1 业务背景

支付生态中存在三类核心资金主体：

| 主体 | 角色 | 典型诉求 |
|------|------|----------|
| **平台** | 收单主体、规则制定者、备付金托管方 | 手续费收入、营销补贴、备付金管理、业财对账 |
| **商户** | 商品/服务提供方 | 待结算余额、提现、分润扣减、退款承担 |
| **用户** | 消费者 / C 端会员 | 钱包余额、充值、消费、退款入账、积分/红包 |

现有 **ai-pay-settle** 已覆盖清算、计费、清分、商户中间户结算链路，但账户能力分散在结算模块（`merchant_settle_account`）与清分凭证（`account_voucher`）中，缺少：

1. **统一账户模型**：平台 / 商户 / 用户账户未在同一套账本体系内管理
2. **复式总账**：业务子账（可用/冻结）与会计总账未严格分离
3. **用户钱包**：C 端余额、充值、消费、退款闭环未独立建模
4. **跨主体转账**：平台补贴、商户分润、用户红包等场景缺乏标准记账接口

**ai-pay-account** 定位为 **统一账户账务中心**，提供多主体、多账户类型、复式记账、余额操作的标准化能力，向上承接交易/清算/营销系统，向下对接银行渠道与财务 ERP。

### 1.2 设计目标

1. **三主体统一建模**：平台、商户、用户在同一套账户体系中开户、记账、查询
2. **复式记账**：每笔业务产生成对的借贷分录，日终可轧账、可对接 ERP
3. **子账分离**：可用余额、冻结余额、在途余额分账户管理，支持 T0/T1 等多时效
4. **资金不错**：乐观锁 + 幂等键 + 流水不可篡改，满足支付级一致性
5. **与清算解耦**：通过事件/RPC 与 ai-pay-settle 协作，账户中心不承载计费逻辑
6. **可扩展**：支持代理商、合伙人等扩展主体（Phase 2），科目与账户类型可配置

### 1.3 系统边界

```mermaid
graph LR
    subgraph upstream [上游业务系统]
        TRADE[交易系统]
        SETTLE[ai-pay-settle<br/>清算结算]
        MKT[营销系统]
        MEMBER[会员系统]
    end
    subgraph core [ai-pay-account]
        ACCT[账户服务]
        LEDGER[账务服务]
        PAY[支付账务编排]
    end
    subgraph downstream [下游]
        BANK[银行/支付渠道]
        ERP[财务 ERP]
        CONSOLE[运营控制台]
    end
    TRADE -->|支付/退款| PAY
    SETTLE -->|清分入账/扣减| ACCT
    MKT -->|补贴/红包| ACCT
    MEMBER -->|开户/绑卡| ACCT
    PAY --> ACCT
    PAY --> LEDGER
    ACCT --> LEDGER
    LEDGER --> ERP
    PAY --> BANK
    CONSOLE --> ACCT
```

**职责划分：**

| 系统 | 职责 | 不负责 |
|------|------|--------|
| ai-pay-account | 开户、余额变更、冻结/解冻、复式分录、对账、用户钱包 | 计费规则、清分比例计算 |
| ai-pay-settle | 单据接入、算费、清分、商户结算出款 | 用户钱包、平台内部户详细管理 |
| 交易系统 | 下单、调起支付、支付结果 | 账务落账 |

### 1.4 与 ai-pay-settle 的关系

```mermaid
sequenceDiagram
    participant S as ai-pay-settle
    participant A as ai-pay-account
    participant ERP as 财务 ERP

    Note over S: 清算清分完成
    S->>A: 商户待结算入账（MQ/RPC）
    A->>A: 更新商户子账 + 写复式分录
    Note over S: 商户提现/打款
    S->>A: 冻结 → 扣减（MQ/RPC）
    A->>A: 更新商户子账 + 写凭证
    A->>ERP: 批量推送会计凭证
    Note over A: 用户侧
    A->>A: 用户充值/消费/退款（独立闭环）
```

**迁移策略：**

- Phase 1：ai-pay-account 新建账户体系；ai-pay-settle 的 `merchant_settle_account` / `account_flow` 通过 **双写 + 对账** 逐步迁移
- Phase 2：结算模块改为调用 ai-pay-account RPC，废弃 settle 库内账户表
- Phase 3：用户钱包、平台内部户全量接入

---

## 第2章 账户体系设计

### 2.1 主体类型（OwnerType）

| 值 | 名称 | owner_id 含义 | 典型场景 |
|----|------|---------------|----------|
| 1 | PLATFORM | 平台主体 ID（默认 0） | 备付金、手续费收入、营销支出 |
| 2 | MERCHANT | merchant_id | 待结算、可提现、退款扣减 |
| 3 | USER | user_id | 钱包余额、充值、消费 |
| 4 | AGENT | agent_id（Phase 2） | 代理分润待结 |
| 5 | PARTNER | partner_id（Phase 2） | 合伙人分成待结 |

### 2.2 账户类型（AccountType）

每个主体可拥有多个 **逻辑账户**（Account），通过 `owner_type + owner_id + account_type + currency` 唯一标识。

| 值 | 名称 | 适用主体 | 说明 |
|----|------|----------|------|
| 101 | PLATFORM_RESERVE | 平台 | 备付金（对应银行实户） |
| 102 | PLATFORM_FEE_INCOME | 平台 | 手续费收入（已实现） |
| 103 | PLATFORM_MARKETING | 平台 | 营销预算户 |
| 201 | MERCHANT_SETTLE | 商户 | 待结算可用余额（对应 settle wait_balance） |
| 202 | MERCHANT_FROZEN | 商户 | 提现/出款冻结户 |
| 203 | MERCHANT_PAYABLE | 商户 | 应付挂账（退款不足时） |
| 301 | USER_WALLET | 用户 | 用户可用余额 |
| 302 | USER_FROZEN | 用户 | 用户冻结（提现、风控） |
| 303 | USER_POINTS | 用户 | 积分/红包（可选，Phase 2） |

### 2.3 账户结构模型

```mermaid
erDiagram
    ACCOUNT_OWNER ||--o{ ACCOUNT : owns
    ACCOUNT ||--o{ ACCOUNT_BALANCE : has
    ACCOUNT ||--o{ ACCOUNT_ENTRY : records
    ACCOUNT_ENTRY ||--o{ LEDGER_ENTRY : generates
    ACCOUNT_TRANSACTION ||--|{ ACCOUNT_ENTRY : contains
    ACCOUNT_TRANSACTION ||--o{ LEDGER_ENTRY : posts

    ACCOUNT_OWNER {
        bigint owner_id PK
        tinyint owner_type
        string owner_name
        tinyint status
    }
    ACCOUNT {
        string account_no PK
        bigint owner_id
        tinyint owner_type
        tinyint account_type
        string currency
        tinyint status
    }
    ACCOUNT_BALANCE {
        string account_no PK
        decimal available
        decimal frozen
        decimal in_transit
        int version
    }
    ACCOUNT_TRANSACTION {
        string txn_no PK
        string biz_no
        tinyint biz_type
        tinyint status
    }
    ACCOUNT_ENTRY {
        bigint entry_id PK
        string txn_no
        string account_no
        tinyint direction
        decimal amount
    }
    LEDGER_ENTRY {
        bigint ledger_id PK
        string txn_no
        string subject_code
        tinyint direction
        decimal amount
    }
```

### 2.4 余额字段语义

| 字段 | 含义 | 变更场景 |
|------|------|----------|
| `available` | 可用余额 | 入账 +、消费/提现 -、冻结 - |
| `frozen` | 冻结余额 | 提现申请 +、打款成功 -、失败解冻 - |
| `in_transit` | 在途余额 | 渠道支付确认前、T+1 未到账 |

**不变量（任意时刻）：**

```
available >= 0
frozen >= 0
in_transit >= 0
```

**商户中间户映射（与 ai-pay-settle 对齐）：**

```
merchant_settle_account.wait_balance  → MERCHANT_SETTLE.available
merchant_settle_account.frozen_balance → MERCHANT_FROZEN.available
```

### 2.5 账户开户规则

| 主体 | 触发时机 | 默认开通账户 |
|------|----------|-------------|
| 平台 | 系统初始化 | RESERVE、FEE_INCOME、MARKETING |
| 商户 | 签约审核通过 | MERCHANT_SETTLE、MERCHANT_FROZEN |
| 用户 | 首次注册/首次支付 | USER_WALLET |

**账户号生成：**

```
account_no = {owner_type(2)}{account_type(3)}{owner_id(补零12位)}{currency(3)}
示例：商户 100001 待结算户 → 022010000000100001CNY
```

---

## 第3章 复式账务设计

### 3.1 双层账务架构

```mermaid
graph TB
    subgraph biz [业务账层 - 客户可见]
        BA[Account Balance<br/>available/frozen/in_transit]
        BE[Account Entry<br/>账户流水]
    end
    subgraph gl [总账层 - 财务可见]
        LE[Ledger Entry<br/>借贷分录]
        SUB[Subject<br/>会计科目]
    end
    TXN[Account Transaction<br/>账务事务] --> BE
    TXN --> LE
    BE -.->|科目映射| LE
```

- **业务账（Account Entry）**：面向产品/运营/商户/用户，记录「谁的账户变了多少」
- **总账（Ledger Entry）**：面向财务/ERP，记录「借什么科目、贷什么科目」
- 一笔 **Account Transaction** 必须同时产生 ≥2 条 Account Entry（复式）和 ≥2 条 Ledger Entry

### 3.2 会计科目表（Subject）

| 科目编码 | 科目名称 | 类型 | 说明 |
|----------|----------|------|------|
| 1001 | 库存现金 | 资产 | 极少使用 |
| 1002 | 银行存款-备付金 | 资产 | 对应 PLATFORM_RESERVE |
| 1101 | 应收账款-渠道 | 资产 | 渠道待结算 |
| 2001 | 预收账款-用户 | 负债 | 用户钱包总负债 |
| 2201 | 应付账款-商户 | 负债 | 商户待结算总负债 |
| 2202 | 应付账款-平台营销 | 负债 | 营销预算 |
| 2203 | 应付账款-代理 | 负债 | Phase 2 |
| 6001 | 主营业务收入-手续费 | 损益 | 平台手续费 |
| 6002 | 其他业务收入-分润 | 损益 | 代理/合伙人 |
| 6401 | 销售费用-营销补贴 | 损益 | 平台补贴支出 |

科目与账户类型映射存于 `subject_account_mapping` 表，支持运营配置。

### 3.3 典型业务分录

#### 3.3.1 C 端用户支付（余额支付）

用户用钱包 100 元向商户 100001 支付：

| 步骤 | 借方 | 贷方 | 金额 | 业务账 |
|------|------|------|------|--------|
| 1 | — | — | 100 | USER_WALLET.available -100 |
| 2 | — | — | 100 | MERCHANT_SETTLE.available +100（或先入在途） |
| 总账 | 2001 预收-用户 | 2201 应付-商户 | 100 | — |

> 若经渠道支付（微信/支付宝），先记备付金入账，再清分至商户，见 3.3.3。

#### 3.3.2 渠道收单 → 清算入账（与 settle 协作）

交易实收 1000 元，清分后商户实收 905.89、平台手续费 6 元（其余为代理/合伙人，Phase 2 扩展）：

| 序号 | 借方科目 | 贷方科目 | 金额 |
|------|----------|----------|------|
| 1 | 1002 备付金 | 2201 应付-商户 | 1000.00 |
| 2 | 2201 应付-商户 | 6001 手续费收入 | 6.00 |
| 3 | 2201 应付-商户 | 2203 应付-代理 | 49.70 |
| … | … | … | … |

业务账：`MERCHANT_SETTLE.available +905.89`，`PLATFORM_FEE_INCOME.available +6.00`

#### 3.3.3 商户提现

| 步骤 | 操作 | 业务账 | 总账 |
|------|------|--------|------|
| 申请 | FREEZE | SETTLE.available -100, FROZEN.available +100 | — |
| 打款成功 | DEDUCT | FROZEN.available -100 | 借 2201 / 贷 1002 |
| 打款失败 | UNFREEZE | SETTLE.available +100, FROZEN.available -100 | — |

#### 3.3.4 用户充值

| 步骤 | 借方 | 贷方 | 业务账 |
|------|------|------|--------|
| 渠道到账 | 1002 备付金 | 2001 预收-用户 | USER_WALLET.available +amount |

#### 3.3.5 退款

| 场景 | 业务账 | 总账 |
|------|--------|------|
| 退至用户钱包 | USER_WALLET +, MERCHANT_SETTLE - | 借 2201 / 贷 2001 |
| 退至渠道 | MERCHANT_SETTLE - | 借 2201 / 贷 1002 |
| 商户余额不足 | 记 MERCHANT_PAYABLE 挂账 | 借 2201 / 贷 2201-挂账 |

#### 3.3.6 平台营销补贴

平台给用户发 10 元红包：

| 借方 | 贷方 | 业务账 |
|------|------|--------|
| 6401 营销费用 | 2001 预收-用户 | PLATFORM_MARKETING -10, USER_WALLET +10 |

### 3.4 账务事务（Account Transaction）

所有余额变更必须包裹在 **账务事务** 内，保证原子性：

```java
/**
 * 一笔账务事务 = 多条账户分录 + 多条总账分录
 * 同一 txn_no 下：sum(借方) = sum(贷方)
 */
public class AccountTransaction {
    String txnNo;       // AC{yyyyMMdd}{10位seq}
    String bizNo;       // 外部业务单号（bill_no / order_no / settle_no）
    BizType bizType;    // 业务类型枚举
    TxnStatus status;   // INIT / SUCCESS / FAILED
    List<AccountEntry> accountEntries;
    List<LedgerEntry> ledgerEntries;
}
```

---

## 第4章 核心业务场景

### 4.1 场景总览

```mermaid
mindmap
  root((ai-pay-account))
    用户
      开户
      充值
      余额支付
      退款入账
      提现
    商户
      签约开户
      清算入账
      提现冻结
      打款扣减
      退款扣减
      应付挂账
    平台
      备付金管理
      手续费归集
      营销补贴
      业财对账
    通用
      转账
      调账
      冻结/解冻
```

### 4.2 用户钱包流程

#### 4.2.1 充值

```mermaid
sequenceDiagram
    participant U as 用户
    participant T as 交易系统
    participant P as 支付渠道
    participant A as ai-pay-account

    U->>T: 发起充值
    T->>P: 调起支付
    P-->>T: 支付成功回调
    T->>A: recharge(bizNo, userId, amount)
    A->>A: 幂等校验 + 事务落账
    A-->>T: 充值成功 + 余额
```

#### 4.2.2 余额支付

```mermaid
sequenceDiagram
    participant U as 用户
    participant T as 交易系统
    participant A as ai-pay-account

    U->>T: 下单选余额支付
    T->>A: pay(bizNo, userId, merchantId, amount)
    A->>A: 扣减 USER_WALLET
    A->>A: 增加 MERCHANT_SETTLE 或 IN_TRANSIT
    A-->>T: 支付成功
    Note over A: 若需 T+1 结算，先入 in_transit
```

#### 4.2.3 退款至钱包

```mermaid
flowchart TD
    R1[退款请求] --> R2{原支付渠道?}
    R2 -->|余额| R3[MERCHANT 扣减 / USER 入账]
    R2 -->|渠道| R4[渠道退款 + 可选补账]
    R3 --> R5[写复式分录]
    R4 --> R5
```

### 4.3 商户账户流程

与 ai-pay-settle 对齐，账户中心提供标准 RPC：

| 接口 | 触发方 | 说明 |
|------|--------|------|
| `creditMerchantSettle` | settle 清分后 | 商户待结算 +amount |
| `freezeForWithdraw` | settle 提现申请 | 可用 → 冻结 |
| `deductFrozen` | settle 打款成功 | 冻结 -amount |
| `unfreeze` | settle 打款失败 | 冻结 → 可用 |
| `debitMerchantSettle` | settle 退款清算 | 可用 -amount |
| `suspendPayable` | 余额不足 | 记应付挂账 |

```mermaid
stateDiagram-v2
    [*] --> AVAILABLE: 清算入账
    AVAILABLE --> FROZEN: 提现申请
    FROZEN --> AVAILABLE: 打款失败解冻
    FROZEN --> SETTLED: 打款成功扣减
    AVAILABLE --> DEBITED: 退款扣减
    DEBITED --> AVAILABLE: 后续入账抵扣挂账
```

### 4.4 平台账户流程

| 场景 | 账户变动 | 说明 |
|------|----------|------|
| 收单入账 | RESERVE + | 渠道资金入备付金 |
| 手续费 | FEE_INCOME + | 清分后归集 |
| 营销补贴 | MARKETING -, USER + | 红包/优惠券 |
| 日终归集 | 子户 → 总户 | 可选资金池管理 |

### 4.5 通用转账

支持平台发起的 **主体间转账**（需审批）：

```
transfer(fromAccountNo, toAccountNo, amount, bizNo, memo)
```

约束：
- 禁止透支（available 不足则失败）
- 同一 bizNo + bizType 幂等
- 产生一借一贷业务账 + 总账

---

## 第5章 领域模型与枚举

### 5.1 核心聚合根

| 聚合根 | 包含 | 一致性边界 |
|--------|------|------------|
| AccountOwner | Account（引用） | 开户/销户/冻结主体 |
| Account | AccountBalance, AccountEntry | 单账户余额 CAS 更新 |
| AccountTransaction | AccountEntry[], LedgerEntry[] | 本地事务：事务 + 分录 + 余额 |
| Subject | SubjectMapping | 科目配置 |

**跨聚合协作：** 仅通过 `txn_no` / `biz_no` 关联，禁止跨分片 JOIN。

### 5.2 枚举字典

#### BizType — 业务类型

| 值 | 名称 | 说明 |
|----|------|------|
| 1 | RECHARGE | 用户充值 |
| 2 | PAY | 支付扣款 |
| 3 | REFUND | 退款 |
| 4 | WITHDRAW | 提现 |
| 5 | SETTLE_CREDIT | 清算入账（来自 settle） |
| 6 | SETTLE_FREEZE | 提现冻结 |
| 7 | SETTLE_DEDUCT | 打款扣减 |
| 8 | SETTLE_UNFREEZE | 打款失败解冻 |
| 9 | TRANSFER | 转账 |
| 10 | ADJUST | 人工调账 |
| 11 | MARKETING | 营销补贴 |
| 12 | FEE_INCOME | 手续费归集 |

#### EntryDirection — 分录方向

| 值 | 名称 |
|----|------|
| 1 | DEBIT 借 |
| 2 | CREDIT 贷 |

#### AccountEntryDirection — 业务账方向

| 值 | 名称 | 对 available 影响 |
|----|------|------------------|
| 1 | IN 入 | + |
| 2 | OUT 出 | - |

#### TxnStatus — 账务事务状态

| 值 | 名称 |
|----|------|
| 0 | INIT |
| 1 | SUCCESS |
| 2 | FAILED |

#### OwnerStatus — 主体状态

| 值 | 名称 | 影响 |
|----|------|------|
| 0 | FROZEN | 禁止出账 |
| 1 | NORMAL | 正常 |
| 2 | CLOSED | 已销户 |

### 5.3 单号规范

| 单号 | 格式 | 示例 | 生成方 |
|------|------|------|--------|
| account_no | 见 2.5 | 022010000000100001CNY | 账户服务 |
| txn_no | `AC{yyyyMMdd}{10位seq}` | AC202607190000000001 | 账务服务 |
| entry_no | `AE{yyyyMMdd}{10位seq}` | AE202607190000000001 | 账务服务 |
| ledger_no | `LE{yyyyMMdd}{10位seq}` | LE202607190000000001 | 账务服务 |

Redis INCR 按日归零，与 ai-pay-settle 单号规范一致。

### 5.4 金额精度

| 场景 | 类型 | 精度 |
|------|------|------|
| 余额/交易金额 | DECIMAL(18,2) | 2 位小数 |
| 费率 | DECIMAL(18,4) | 4 位小数 |
| 舍入 | RoundingMode.HALF_UP | — |

---

## 第6章 数据模型

### 6.1 库划分

| 库名 | 职责 | 核心表 |
|------|------|--------|
| pay_account_db | 账户与业务账 | account_owner, account, account_balance, account_entry, account_transaction |
| pay_ledger_db | 总账 | ledger_entry, subject, subject_account_mapping |
| pay_account_config_db | 配置与路由 | account_route, idempotent_record |

生产环境可与 ai-pay-settle 共用集群不同 schema，或独立集群。

### 6.2 核心表 DDL

#### account_owner — 账户主体

```sql
CREATE TABLE account_owner (
  owner_id        BIGINT       NOT NULL COMMENT '主体ID',
  owner_type      TINYINT      NOT NULL COMMENT '1平台 2商户 3用户 4代理 5合伙人',
  owner_name      VARCHAR(128) NOT NULL COMMENT '主体名称',
  status          TINYINT      NOT NULL DEFAULT 1 COMMENT '0冻结 1正常 2销户',
  ext_info        JSON         COMMENT '扩展信息',
  create_time     DATETIME     NOT NULL,
  update_time     DATETIME     NOT NULL,
  PRIMARY KEY (owner_id, owner_type)
) COMMENT='账户主体';
```

#### account — 逻辑账户

```sql
CREATE TABLE account (
  account_no      VARCHAR(32)  NOT NULL COMMENT '账户号',
  owner_id        BIGINT       NOT NULL,
  owner_type      TINYINT      NOT NULL,
  account_type    SMALLINT     NOT NULL COMMENT '账户类型枚举',
  currency        CHAR(3)      NOT NULL DEFAULT 'CNY',
  status          TINYINT      NOT NULL DEFAULT 1 COMMENT '0冻结 1正常 2销户',
  create_time     DATETIME     NOT NULL,
  update_time     DATETIME     NOT NULL,
  PRIMARY KEY (account_no),
  UNIQUE KEY uk_owner_type (owner_type, owner_id, account_type, currency)
) COMMENT='逻辑账户';
```

#### account_balance — 账户余额

```sql
CREATE TABLE account_balance (
  account_no      VARCHAR(32)    NOT NULL,
  available       DECIMAL(18,2)  NOT NULL DEFAULT 0 COMMENT '可用余额',
  frozen          DECIMAL(18,2)  NOT NULL DEFAULT 0 COMMENT '冻结余额',
  in_transit      DECIMAL(18,2)  NOT NULL DEFAULT 0 COMMENT '在途余额',
  version         INT            NOT NULL DEFAULT 0 COMMENT '乐观锁',
  update_time     DATETIME       NOT NULL,
  PRIMARY KEY (account_no),
  CONSTRAINT chk_available CHECK (available >= 0),
  CONSTRAINT chk_frozen CHECK (frozen >= 0),
  CONSTRAINT chk_in_transit CHECK (in_transit >= 0)
) COMMENT='账户余额';
```

#### account_transaction — 账务事务

```sql
CREATE TABLE account_transaction (
  txn_no          VARCHAR(32)  NOT NULL COMMENT '账务事务号',
  biz_no          VARCHAR(64)  NOT NULL COMMENT '外部业务单号',
  biz_type        TINYINT      NOT NULL COMMENT '业务类型',
  owner_id        BIGINT       COMMENT '分片键-主关联主体',
  owner_type      TINYINT      COMMENT '分片键',
  total_amount    DECIMAL(18,2) NOT NULL COMMENT '事务总金额',
  status          TINYINT      NOT NULL COMMENT '0INIT 1SUCCESS 2FAILED',
  memo            VARCHAR(256) COMMENT '备注',
  create_time     DATETIME     NOT NULL,
  update_time     DATETIME     NOT NULL,
  PRIMARY KEY (txn_no),
  UNIQUE KEY uk_biz (biz_no, biz_type)
) COMMENT='账务事务';
```

#### account_entry — 业务账分录

```sql
CREATE TABLE account_entry (
  entry_id        BIGINT         NOT NULL AUTO_INCREMENT,
  entry_no        VARCHAR(32)    NOT NULL,
  txn_no          VARCHAR(32)    NOT NULL,
  account_no      VARCHAR(32)    NOT NULL,
  direction       TINYINT        NOT NULL COMMENT '1入 2出',
  amount          DECIMAL(18,2)  NOT NULL,
  before_avail    DECIMAL(18,2)  NOT NULL COMMENT '变动前可用',
  after_avail     DECIMAL(18,2)  NOT NULL COMMENT '变动后可用',
  before_frozen   DECIMAL(18,2)  NOT NULL DEFAULT 0,
  after_frozen    DECIMAL(18,2)  NOT NULL DEFAULT 0,
  create_time     DATETIME       NOT NULL,
  PRIMARY KEY (entry_id),
  UNIQUE KEY uk_entry_no (entry_no),
  KEY idx_txn (txn_no),
  KEY idx_account_time (account_no, create_time)
) COMMENT='业务账分录/账户流水';
```

#### ledger_entry — 总账分录

```sql
CREATE TABLE ledger_entry (
  ledger_id       BIGINT         NOT NULL AUTO_INCREMENT,
  ledger_no       VARCHAR(32)    NOT NULL,
  txn_no          VARCHAR(32)    NOT NULL,
  subject_code    VARCHAR(16)    NOT NULL COMMENT '科目编码',
  direction       TINYINT        NOT NULL COMMENT '1借 2贷',
  amount          DECIMAL(18,2)  NOT NULL,
  biz_date        DATE           NOT NULL COMMENT '会计日期',
  sync_status     TINYINT        NOT NULL DEFAULT 0 COMMENT '0待同步 1已同步 2失败',
  create_time     DATETIME       NOT NULL,
  PRIMARY KEY (ledger_id),
  UNIQUE KEY uk_ledger_no (ledger_no),
  KEY idx_txn (txn_no),
  KEY idx_subject_date (subject_code, biz_date)
) COMMENT='总账复式分录';
```

#### subject — 会计科目

```sql
CREATE TABLE subject (
  subject_code    VARCHAR(16)  NOT NULL,
  subject_name    VARCHAR(64)  NOT NULL,
  subject_type    TINYINT      NOT NULL COMMENT '1资产 2负债 3损益',
  parent_code     VARCHAR(16)  COMMENT '上级科目',
  status          TINYINT      NOT NULL DEFAULT 1,
  PRIMARY KEY (subject_code)
) COMMENT='会计科目';
```

#### subject_account_mapping — 科目账户映射

```sql
CREATE TABLE subject_account_mapping (
  id              BIGINT       NOT NULL AUTO_INCREMENT,
  account_type    SMALLINT     NOT NULL,
  subject_code    VARCHAR(16)  NOT NULL,
  direction       TINYINT      NOT NULL COMMENT '余额增加时借贷方向',
  status          TINYINT      NOT NULL DEFAULT 1,
  PRIMARY KEY (id),
  UNIQUE KEY uk_account_type (account_type)
) COMMENT='账户类型与科目映射';
```

#### merchant_payable_suspend — 商户应付挂账（与 settle 对齐）

```sql
CREATE TABLE merchant_payable_suspend (
  id              BIGINT         NOT NULL AUTO_INCREMENT,
  merchant_id     BIGINT         NOT NULL,
  biz_no          VARCHAR(64)    NOT NULL,
  suspend_amount  DECIMAL(18,2)  NOT NULL,
  settled_amount  DECIMAL(18,2)  NOT NULL DEFAULT 0,
  status          TINYINT        NOT NULL COMMENT '0挂账中 1已结清',
  create_time     DATETIME       NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_biz (biz_no)
) COMMENT='商户应付挂账';
```

### 6.3 分库分表策略

| 表 | 分片键 | 策略 |
|----|--------|------|
| account, account_balance | owner_id | 按 owner_id % 16 分库分表 |
| account_transaction, account_entry | owner_id | 同上 |
| ledger_entry | biz_date | 按月分区（单表 > 3000 万行） |

用户账户：`owner_id = user_id`，与商户分片隔离，可独立扩容。

---

## 第7章 接口设计

### 7.1 服务划分

```mermaid
graph TB
    subgraph pay-account [ai-pay-account 模块]
        API[pay-account-api]
        ACCESS[pay-account-access]
        CORE[pay-account-core]
        LEDGER[pay-account-ledger]
        APP[pay-account-app]
    end
    APP --> ACCESS
    APP --> CORE
    APP --> LEDGER
    ACCESS --> API
    CORE --> API
    LEDGER --> API
```

| 模块 | 职责 |
|------|------|
| pay-account-api | RPC/HTTP 接口契约、DTO |
| pay-account-access | HTTP 网关、MQ 消费 |
| pay-account-core | 开户、余额操作、账务事务 |
| pay-account-ledger | 总账、科目、ERP 同步 |
| pay-account-app | Spring Boot 启动聚合 |

### 7.2 核心 RPC 接口

#### AccountService — 账户管理

```java
/** 开户（幂等：owner_type + owner_id） */
OpenAccountResult openAccount(OpenAccountRequest req);

/** 查询账户列表 */
List<AccountDTO> listAccounts(OwnerType ownerType, Long ownerId);

/** 查询余额 */
BalanceDTO getBalance(String accountNo);
```

#### AccountTxnService — 账务事务

```java
/** 通用记账（内部编排） */
TxnResult postTransaction(PostTransactionRequest req);

/** 用户充值 */
TxnResult recharge(RechargeRequest req);

/** 用户余额支付 */
TxnResult pay(PayRequest req);

/** 退款 */
TxnResult refund(RefundRequest req);

/** 商户清算入账 - 供 ai-pay-settle 调用 */
TxnResult creditMerchantSettle(SettleCreditRequest req);

/** 商户提现冻结 */
TxnResult freezeForWithdraw(SettleFreezeRequest req);

/** 打款成功扣减冻结 */
TxnResult deductFrozen(SettleDeductRequest req);

/** 打款失败解冻 */
TxnResult unfreeze(SettleUnfreezeRequest req);

/** 商户退款扣减 */
TxnResult debitMerchantSettle(SettleDebitRequest req);
```

#### LedgerService — 总账

```java
/** 查询事务分录 */
List<LedgerEntryDTO> getByTxnNo(String txnNo);

/** 日终试算平衡 */
TrialBalanceResult trialBalance(LocalDate bizDate);

/** 触发 ERP 同步 */
void syncToErp(LocalDate bizDate);
```

### 7.3 HTTP API 摘要

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/api/v1/account/open` | 开户 |
| GET | `/api/v1/account/balance` | 余额查询 |
| GET | `/api/v1/account/entries` | 流水分页 |
| POST | `/api/v1/wallet/recharge` | 用户充值 |
| POST | `/api/v1/wallet/pay` | 余额支付 |
| POST | `/api/v1/wallet/refund` | 退款 |
| POST | `/api/v1/merchant/settle/credit` | 商户入账（内部） |
| POST | `/api/v1/ledger/trial-balance` | 试算平衡（运营） |

**统一响应：**

```json
{
  "code": 0,
  "message": "success",
  "data": {},
  "traceId": "abc123"
}
```

### 7.4 请求示例：商户清算入账

```json
POST /api/v1/merchant/settle/credit
{
  "bizNo": "CL20260719000001",
  "merchantId": 100001,
  "amount": 905.89,
  "platformFee": 6.00,
  "bizTime": "2026-07-19T12:00:00+08:00",
  "ext": {
    "billNo": "CL20260719000001",
    "agentShares": []
  }
}
```

---

## 第8章 核心流程实现

### 8.1 记账引擎伪代码

```java
@Transactional
public TxnResult postTransaction(PostTransactionRequest req) {
    // 1. 幂等
    if (txnRepo.existsByBizNoAndType(req.getBizNo(), req.getBizType())) {
        return TxnResult.idempotent(txnRepo.findByBizNo(req.getBizNo()));
    }

    // 2. 校验：借贷平衡
    validateBalance(req.getAccountEntries(), req.getLedgerEntries());

    // 3. 创建事务
    AccountTransaction txn = txnRepo.createInit(req);

    // 4. 按 account_no 排序加锁，防死锁
    List<AccountEntry> entries = sortByAccountNo(req.getAccountEntries());
    for (AccountEntry e : entries) {
        updateBalanceWithCas(e);  // 乐观锁重试 3 次
        entryRepo.save(e);
    }

    // 5. 写总账
    for (LedgerEntry le : req.getLedgerEntries()) {
        ledgerRepo.save(le);
    }

    // 6. 事务成功
    txnRepo.markSuccess(txn.getTxnNo());
    return TxnResult.success(txn);
}
```

### 8.2 余额 CAS 更新

```java
private void updateBalanceWithCas(AccountEntry e) {
    for (int i = 0; i < 3; i++) {
        AccountBalance bal = balanceRepo.findByAccountNo(e.getAccountNo());
        BigDecimal newAvail = bal.available.add(e.getAvailableDelta());
        BigDecimal newFrozen = bal.frozen.add(e.getFrozenDelta());
        assertNonNegative(newAvail, newFrozen);

        if (balanceRepo.updateCas(bal.accountNo, newAvail, newFrozen, bal.version)) {
            e.setBeforeAfter(bal, newAvail, newFrozen);
            return;
        }
    }
    throw new ConcurrentUpdateException();
}
```

### 8.3 与 ai-pay-settle 集成

**模式：本地事务 + Outbox（settle 侧已有）→ account 消费幂等**

```mermaid
sequenceDiagram
    participant Split as pay-split
    participant OB as outbox
    participant MQ as RocketMQ
    participant Acc as ai-pay-account

    Split->>OB: 清分完成写 outbox
    OB->>MQ: account_credit_topic
    MQ->>Acc: creditMerchantSettle
    Acc->>Acc: 幂等落账 + 复式分录
```

Topic 规划：

| Topic | 生产者 | 消费者 | 说明 |
|-------|--------|--------|------|
| account_credit_topic | settle | account | 商户清算入账 |
| account_debit_topic | settle | account | 退款扣减 |
| account_settle_op_topic | settle | account | 冻结/扣减/解冻 |
| account_ledger_sync_topic | account | ERP 适配器 | 凭证同步 |

---

## 第9章 一致性、幂等与容错

### 9.1 四条铁律

**资金不错 · 状态可追溯 · 幂等可重放 · 人机协同**

### 9.2 幂等设计

| 场景 | 幂等键 | 实现 |
|------|--------|------|
| 账务事务 | biz_no + biz_type | account_transaction.uk_biz |
| MQ 消费 | biz_no + biz_type | 同上 |
| RPC 调用 | Request-Id | Redis SETNX 24h |
| ERP 同步 | batch_no | Idempotency-Key |

### 9.3 并发控制

| 层级 | 手段 |
|------|------|
| 单账户 | account_balance.version 乐观锁 |
| 多账户事务 | account_no 字典序加锁 |
| 热点商户 | Redis 分布式锁（可选） |
| 分片 | owner_id 路由，同用户/商户落同分片 |

### 9.4 异常场景

| 场景 | 策略 |
|------|------|
| 退款乱序 | 等待原支付 txn 完成或记挂账 |
| 商户余额不足 | merchant_payable_suspend 挂账，后续入账优先抵扣 |
| 事务半成功 | 本地事务保证原子；跨服务用 Outbox + 补偿 Job |
| 乐观锁冲突 | 重试 3 次，失败告警 |
| 总账不平 | 拒绝 postTransaction，P0 告警 |
| ERP 同步失败 | retry 5 次 → 人工补推 |

### 9.5 补偿 Job

| Job | 频率 | 职责 |
|-----|------|------|
| TxnCompensateJob | 5min | 修复 INIT 超时事务 |
| LedgerSyncJob | 5min | ERP 凭证推送 |
| BalanceReconcileJob | 日 06:00 | 业务账 vs 总账 vs 备付金 |
| SuspendSettleJob | 1h | 挂账自动抵扣 |

---

## 第10章 对账体系

### 10.1 对账类型

| 类型 | 频率 | 公式/参与方 |
|------|------|-------------|
| 账户流水 vs 余额 | 日 | SUM(entry) = balance 变动 |
| 业务账 vs 总账 | 日 | 同一 txn_no 借贷相等 |
| 用户负债 vs 钱包 | 日 | SUM(USER_WALLET) = 科目 2001 |
| 商户负债 vs 中间户 | 日 | SUM(MERCHANT_SETTLE) = 科目 2201 |
| 备付金账实 | 日 | 1002 科目 = 银行余额 |
| 与 settle 对账 | 日 | account_entry vs account_flow |

### 10.2 试算平衡 SQL

```sql
SELECT biz_date,
       SUM(CASE WHEN direction = 1 THEN amount ELSE 0 END) AS debit_total,
       SUM(CASE WHEN direction = 2 THEN amount ELSE 0 END) AS credit_total
FROM ledger_entry
WHERE biz_date = CURDATE() - INTERVAL 1 DAY
GROUP BY biz_date
HAVING debit_total <> credit_total;
```

### 10.3 账户余额校验

```sql
SELECT a.account_no,
       b.available + b.frozen + b.in_transit AS balance_total,
       COALESCE(SUM(CASE WHEN e.direction = 1 THEN e.amount ELSE -e.amount END), 0) AS entry_net
FROM account a
JOIN account_balance b ON a.account_no = b.account_no
LEFT JOIN account_entry e ON e.account_no = a.account_no
GROUP BY a.account_no, b.available, b.frozen, b.in_transit
HAVING balance_total <> entry_net;
```

---

## 第11章 安全与权限

### 11.1 接口安全

| 调用方 | 认证 | 说明 |
|--------|------|------|
| 交易系统 | mTLS + API Key | 用户支付/充值 |
| ai-pay-settle | 内部 RPC + 服务 Token | 商户入账/扣减 |
| 运营控制台 | RBAC + 双人审批 | 调账、冻结 |
| ERP | Bearer Token + IP 白名单 | 凭证拉取 |

### 11.2 敏感操作

| 操作 | 审批 |
|------|------|
| 人工调账 ADJUST | 财务双人审批 |
| 单笔调账 > 5 万 | 超级管理员 + 财务 |
| 平台备付金手工变动 | 禁止 API，仅银企直连 |

### 11.3 审计

所有 `ADJUST`、`TRANSFER`、开户/销户写 **audit_log**，永久留存。

---

## 第12章 非功能性需求

### 12.1 性能目标

| 场景 | 目标 |
|------|------|
| 余额查询 P99 | < 20ms |
| 单笔记账 P99 | < 50ms |
| 记账吞吐 | 3000 TPS（分片并行） |
| 日终对账 | 千万级账户 < 1h |

### 12.2 可用性

- 核心记账服务：**99.99%**
- 多 AZ 部署，数据库主从 + 半同步
- 降级：查询可走只读副本；写操作不降级

### 12.3 监控指标

| 域 | 指标 | 阈值 |
|----|------|------|
| 记账 | postTransaction 失败率 | > 0.01% 告警 |
| 余额 | CAS 冲突率 | > 5% 告警 |
| 对账 | 试算不平 | ≠ 0 P0 |
| 备付金 | 账实差异 | ≠ 0 P0 |
| ERP | 同步积压 | > 1 万条告警 |

### 12.4 技术栈（建议）

与 ai-pay-settle 保持一致，降低运维成本：

| 组件 | 版本 |
|------|------|
| Java | 17 |
| Spring Boot | 3.2.x |
| MyBatis-Plus | 3.5.x |
| MySQL | 8.0 |
| Redis | 7 |
| RocketMQ | 5.x |

---

## 第13章 实施路线

### Phase 1 — 基础账户（4 周）

- [ ] 账户主体/账户/余额/流水表
- [ ] 开户、余额查询、记账引擎
- [ ] 商户 MERCHANT_SETTLE / FROZEN 与 settle 双写
- [ ] 复式总账 + 日终试算

### Phase 2 — 用户钱包（3 周）

- [ ] USER_WALLET 充值/支付/退款
- [ ] 与交易系统对接
- [ ] 用户流水查询 API

### Phase 3 — 迁移与 ERP（3 周）

- [ ] settle 账户表只读切换至 account
- [ ] ERP 凭证批量同步
- [ ] 全量对账报表

### Phase 4 — 扩展（按需）

- [ ] 代理/合伙人账户
- [ ] 积分/红包账户
- [ ] 多币种

---

## 附录 A：错误码

| 码段 | 含义 |
|------|------|
| 10xxx | 账户（10001 账户不存在，10002 余额不足） |
| 11xxx | 账务（11001 借贷不平，11002 重复事务） |
| 12xxx | 主体（12001 主体已冻结，12002 已销户） |
| 13xxx | 总账（13001 科目不存在，13002 ERP 同步失败） |

---

## 附录 B：与 ai-pay-settle 表映射

| ai-pay-settle | ai-pay-account |
|---------------|----------------|
| merchant_settle_account | account(MERCHANT_SETTLE) + account_balance |
| merchant_settle_account.frozen_balance | account(MERCHANT_FROZEN) + account_balance |
| account_flow | account_entry |
| account_voucher | ledger_entry |
| merchant_payable_suspend | merchant_payable_suspend（保留） |

---

## 附录 C：术语表

| 术语 | 英文 | 说明 |
|------|------|------|
| 业务账 | Sub-ledger | 面向用户的账户流水 |
| 总账 | General Ledger | 面向财务的复式分录 |
| 账务事务 | Account Transaction | 原子记账单元 |
| 备付金 | Reserve | 平台在银行托管的资金 |
| 中间户 | Settlement Account | 商户待结算账面余额 |

---

*文档结束 — 评审通过后进入详细设计与开发阶段*
