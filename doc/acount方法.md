# 账务记录逻辑审查与正确性证明

> 审查范围：`PostingEngine`（子账过账）、`DefaultLedgerPoster`（总账过账）、`DebitCreditBalanceValidator`（借贷平衡校验）、`AccountQueryServiceImpl`（余额/试算平衡查询）。  
> 审查日期：2026-07-24  
> 数据环境：Flyway V1/V2 种子 + 30 TPS × 5 分钟 Dubbo 压测后的 `TENANT_DEMO` 库内数据。

---

## 1. 结论摘要

| 维度 | 结论 |
|------|------|
| **充值（RECHARGE）记账规则** | ✅ 正确：子账两笔、总账两笔，借贷金额相等 |
| **支付（PAY）记账规则** | ✅ 正确：子账两笔、总账两笔，借贷金额相等 |
| **总账借贷平衡** | ✅ 代码强制校验 + 库内试算 `debit = credit` |
| **子账流水连续性** | ✅ `balance_after` 与 `balance_before ± amount` 一致（0 条异常） |
| **余额快照一致性** | ✅ `account_balance.available` = 最后一笔 `account_entry.balance_after` |
| **原子性** | ✅ 单事务：`account_transaction` → `account_entry` + CAS 余额 → `ledger_entry` |
| **幂等** | ✅ `(tenant_id, biz_no, biz_type)` 唯一 + `request_digest` 冲突检测 |
| **退款/结算/冻结等** | ⚠️ 未实现（API 存在，抛 `POSTING_RULE_NOT_FOUND`） |
| **总账↔子账 entry_id 关联** | ⚠️ `ledger_entry.account_entry_id` 为合成 ID，非真实 `entry_id` |

**总体判定：在当前已实现的 RECHARGE / PAY 场景下，账务记录逻辑是正确的；双层账本借贷平衡、余额变动可追溯，并已在压测数据上得到 SQL 级证明。**

---

## 2. 双层账务模型

```
业务请求
  └─ PostingEngine.executePosting()          [@Transactional]
        ├─ account_transaction              交易头（幂等键、状态机）
        ├─ account_entry × N                子账分录（按 account_no 记余额变动）
        ├─ account_balance                  CAS 更新可用余额快照
        └─ DefaultLedgerPoster.post()       总账凭证
              └─ ledger_entry × M           总账分录（按 subject_code 借贷）
```

| 表 | 作用 | 关键约束 |
|----|------|----------|
| `account_transaction` | 业务交易头 | `UNIQUE(tenant_id, biz_no, biz_type)` |
| `account_entry` | 子账分录 | `balance_before/after` 流水、`UNIQUE(tenant_id, transaction_no, entry_seq)` |
| `account_balance` | 余额快照 | `version` 乐观锁 CAS |
| `ledger_entry` | 总账分录 | `UNIQUE(tenant_id, voucher_no, entry_seq)` |

---

## 3. 核心方法与职责

### 3.1 PostingEngine — 子账过账引擎

**文件：** `pay-account-core/.../PostingEngine.java`

| 方法 | 职责 |
|------|------|
| `recharge(RechargeCommand)` | 组装充值分录计划并执行 |
| `pay(PayCommand)` | 组装支付分录计划并执行 |
| `executePosting(...)` | 幂等检查 → 写 INIT 交易 → 应用计划 → 过总账 → SUCCESS/FAILED |
| `applyLeg(...)` | 单腿 CAS 余额 + 写 `account_entry`（最多 5 次重试） |
| `mutateAvailable(...)` | 按账户 `normal_balance_direction` 计算余额增减 |

**余额变动公式**（`mutateAvailable`）：

```
creditNormal = (normal_balance_direction == "CREDIT")
increases    = (creditNormal == (direction == CREDIT))
balanceAfter = increases ? balanceBefore + amount : balanceBefore - amount
```

| 账户类型 | normal_direction | DEBIT 分录 | CREDIT 分录 |
|----------|------------------|------------|-------------|
| 平台备付金 `PLATFORM_RESERVE` | DEBIT（资产） | 余额 ↑ | 余额 ↓ |
| 用户钱包 `USER_WALLET` | CREDIT（负债） | 余额 ↓ | 余额 ↑ |
| 商户应付 `MERCHANT_PAYABLE` | CREDIT（负债） | 余额 ↓ | 余额 ↑ |

**CAS 更新**（`AccountBalanceMapper.updateBalancesCas`）：

```sql
UPDATE account_balance
   SET available_balance = ?, version = version + 1, ...
 WHERE tenant_id = ? AND account_no = ? AND version = ?
   AND available_balance >= 0   -- 非负约束
```

### 3.2 DefaultLedgerPoster — 总账过账

**文件：** `pay-account-ledger/.../DefaultLedgerPoster.java`

1. 调用 `DebitCreditBalanceValidator.validate(voucher)` — 借贷必须平衡  
2. 检查凭证号未重复  
3. 批量写入 `ledger_entry`

### 3.3 DebitCreditBalanceValidator — 总账平衡校验

**文件：** `pay-account-ledger/.../DebitCreditBalanceValidator.java`

对每个币种：`Σ(DEBIT) == Σ(CREDIT)`，否则抛 `UnbalancedVoucherException`。

### 3.4 AccountQueryServiceImpl — 查询与试算

| 方法 | 逻辑 |
|------|------|
| `getBalance` | 读 `account_balance` 快照 |
| `getTrialBalance` | 按会计日汇总 `ledger_entry` 借贷合计，返回 `balanced` 标志 |

---

## 4. 业务记账规则（已实现）

### 4.1 充值 RECHARGE（金额 = A）

**子账（account_entry）**

| 序号 | 账户 | 方向 | 余额效果 |
|------|------|------|----------|
| 1 | 平台备付金 `011010000000000001` | DEBIT | +A |
| 2 | 用户钱包 `013010000000000001` | CREDIT | +A |

**总账（ledger_entry）**

| 序号 | 科目 | 方向 | 科目含义 |
|------|------|------|----------|
| 1 | `100202` CHANNEL_RESERVE | DEBIT | 渠道备付金（资产） |
| 2 | `220301` USER_RECEIPTS_IN_ADVANCE | CREDIT | 用户预收（负债） |

**业务含义：** 渠道资金进入平台备付金，同时对用户形成预收负债。

### 4.2 支付 PAY（金额 = A）

**子账（account_entry）**

| 序号 | 账户 | 方向 | 余额效果 |
|------|------|------|----------|
| 1 | 用户钱包 `013010000000000001` | DEBIT | −A |
| 2 | 商户应付 `022030000000000001` | CREDIT | +A |

**总账（ledger_entry）**

| 序号 | 科目 | 方向 | 科目含义 |
|------|------|------|----------|
| 1 | `220301` USER_RECEIPTS_IN_ADVANCE | DEBIT | 冲减用户预收 |
| 2 | `220302` MERCHANT_PAYABLE | CREDIT | 增加商户应付 |

**业务含义：** 用户预收减少，商户应付增加。

---

## 5. 正确性证明

### 5.1 证明 A — 单笔交易子账借贷金额守恒

对任意成功交易 `T`，设子账分录集合为 `E(T)`：

```
∀ T: Σ_{e∈E(T), direction=DEBIT} amount(e) = Σ_{e∈E(T), direction=CREDIT} amount(e)
```

**代码保证：** `recharge` / `pay` 均构造恰好 2 条 `PostingLeg`，一 DEBIT 一 CREDIT，共用同一 `amount`。

**形式化（充值）：**

```
Leg1: platform DEBIT  A
Leg2: user     CREDIT A
⇒ DEBIT 合计 = CREDIT 合计 = A
```

**形式化（支付）：** 同理，DEBIT 用户 A，CREDIT 商户 A。

---

### 5.2 证明 B — 单笔交易总账借贷平衡

对凭证 `V(T)`（`voucher_no = "V" + transaction_no`），`DebitCreditBalanceValidator` 在持久化前执行：

```
∀ currency: Σ(DEBIT) = Σ(CREDIT)
```

**代码保证：** 每条 `recharge`/`pay` 构造 2 行 `LedgerLine`，借贷各一行、金额相同；校验器在 `DefaultLedgerPoster.post()` 入口强制执行。

---

### 5.3 证明 C — 子账流水与余额公式一致

对每条 `account_entry` 记录 `e`，关联账户 `a`：

```
若 a.normal_balance_direction = CREDIT:
  direction=CREDIT ⇒ balance_after = balance_before + amount
  direction=DEBIT  ⇒ balance_after = balance_before − amount

若 a.normal_balance_direction = DEBIT:
  direction=DEBIT  ⇒ balance_after = balance_before + amount
  direction=CREDIT ⇒ balance_after = balance_before − amount
```

**代码保证：** `applyLeg` 先用 `mutateAvailable` 计算 `after`，再写入 `balance_before/after`；若 `after < 0` 抛 `INSUFFICIENT_BALANCE`，事务回滚。

---

### 5.4 证明 D — 余额快照 = 最后一笔流水余额

成功 CAS 后，`account_balance.available_balance` 被设为该次 `applyLeg` 的 `after`，且与 `account_entry.balance_after` 同值写入。

**归纳：** 初始快照正确（V2 种子）+ 每笔 CAS 原子更新 ⇒ 当前快照恒等于该账户最后一条成功分录的 `balance_after`。

---

### 5.5 证明 E — 原子性（全成功或全失败）

`executePosting` 标注 `@Transactional(rollbackFor = Exception.class)`：

```
成功路径: INIT → applyPlan(子账) → ledgerPoster.post(总账) → SUCCESS
失败路径: catch → FAILED → throw → 整事务回滚（子账/总账/余额均不落库）
```

因此不会出现「子账已记、总账未记」或「余额已改、分录缺失」的中间态。

---

### 5.6 证明 F — 幂等性

**唯一键：** `UNIQUE(tenant_id, biz_no, biz_type)`

**逻辑：**

1. 首次请求：插入 `INIT` 交易，执行过账  
2. 重复请求（相同 digest）：直接返回已有 `PostingResult`，`idempotent=true`  
3. 相同 biz_key 不同 digest：抛 `IDEMPOTENCY_CONFLICT`

---

### 5.7 证明 G — 压测数据的 SQL 级验证（运行时证据）

在 `TENANT_DEMO` 压测后（1499 笔 RECHARGE + 1378 笔 PAY 成功）执行：

**G1. 总账试算平衡**

```sql
SELECT accounting_date,
       SUM(CASE WHEN direction='DEBIT'  THEN amount ELSE 0 END) AS debit_total,
       SUM(CASE WHEN direction='CREDIT' THEN amount ELSE 0 END) AS credit_total
FROM ledger_entry WHERE tenant_id='TENANT_DEMO'
GROUP BY accounting_date;
```

| accounting_date | debit_total | credit_total |
|-----------------|-------------|--------------|
| 2026-07-23 | **2188.0000** | **2188.0000** |

理论值：`1499 × 1.00 + 1378 × 0.50 = 1499 + 689 = 2188` ✅

**G2. 子账流水公式校验**

```sql
-- 检查 balance_after 是否与 mutateAvailable 公式一致
SELECT COUNT(*) AS broken_flow FROM account_entry e
JOIN account a ON ...
WHERE ... formula mismatch ...;
```

结果：**broken_flow = 0** ✅

**G3. 余额快照与最后一笔流水一致**

| account_no | 账户 | snapshot | last_entry_after |
|------------|------|----------|------------------|
| 011010000000000001 | 平台备付金 | 1000001498.0000 | 1000001498.0000 |
| 013010000000000001 | 用户钱包 | 100810.0000 | 100810.0000 |
| 022030000000000001 | 商户应付 | 689.0000 | 689.0000 |

**手工验算（用户钱包）：**

```
初始余额           = 100,000.00
+ 1499 笔充值 × 1.00 = +1,499.00
− 1378 笔支付 × 0.50 = −689.00
= 100,810.00  ✅ 与库一致
```

**G4. 单凭证总账借贷**

```sql
SELECT voucher_no, SUM(debit), SUM(credit)
FROM ledger_entry GROUP BY voucher_no HAVING debit <> credit;
```

结果：**0 行**（每张凭证借贷相等）✅

**G5. 子账与总账金额对齐（抽样）**

| transaction_no | biz_type | sub_debit | gl_debit |
|----------------|----------|-----------|----------|
| TX...432 | PAY | 0.5000 | 0.5000 |
| TX...840 | PAY | 0.5000 | 0.5000 |
| TX...336 | PAY | 0.5000 | 0.5000 |

---

## 6. 不变量清单

| 编号 | 不变量 | 实现方式 | 验证状态 |
|------|--------|----------|----------|
| I1 | 总账借贷平衡 | `DebitCreditBalanceValidator` | ✅ 代码 + SQL |
| I2 | 子账单笔借贷金额相等 | 分录计划固定 2 腿同额 | ✅ 代码 |
| I3 | 可用余额非负 | 预检 + CAS `>= 0` | ✅ 代码 |
| I4 | 余额快照 = 最后流水 | CAS 同事务写 entry | ✅ SQL |
| I5 | 流水连续性 | `mutateAvailable` 写 before/after | ✅ SQL (0 broken) |
| I6 | 交易原子性 | `@Transactional` | ✅ 代码 |
| I7 | 幂等 | DB 唯一键 + digest | ✅ 代码 |
| I8 | 子账借贷 validator | — | ❌ 未单独实现 |
| I9 | 多账户加锁顺序 | — | ❌ 未强制（当前 2 腿场景可工作） |
| I10 | 总账 entry_id 真实关联 | `attachEntryIds` 合成 ID | ⚠️ 追溯性缺陷 |

---

## 7. 已知问题与改进建议

### 7.1 不影响 RECHARGE/PAY 正确性，但应后续修复

1. **`ledger_entry.account_entry_id` 关联错误**  
   `attachEntryIds()` 生成 `"AE" + transactionNo + "-" + seq`，与 `account_entry.entry_id`（`"AE" + snowflake`）不一致，影响总账→子账穿透查询。

2. **幂等中间态**  
   `INIT` 状态在进程崩溃后不会被自动重试；`FAILED` 同 key 请求直接返回失败，未实现设计文档中的重试语义。

3. **`request_digest` 强度不足**  
   使用 `Objects.hash`（32 位），存在碰撞理论风险；建议改为 SHA-256。

4. **余额查询硬编码 CNY**  
   `AccountQueryServiceImpl.getBalance` 返回 `"CNY"` 而非账户实际币种。

5. **未实现场景**  
   `refund`、`settleMerchant`、`freeze` 等仅在 API 层占位，无记账规则。

6. **压测并发冲突**  
   PAY 在 30 TPS 下约 1.4% 请求因 `CONCURRENT_UPDATE` 失败，属 CAS 预期行为，非账务错误。

### 7.2 建议补充的自动化证明

```sql
-- 可纳入 CI 的日终校验脚本（示例）

-- 1) 总账试算
SELECT tenant_id, accounting_date,
       SUM(CASE WHEN direction='DEBIT' THEN amount ELSE -amount END) AS imbalance
FROM ledger_entry GROUP BY tenant_id, accounting_date HAVING imbalance <> 0;

-- 2) 快照 vs 流水
SELECT b.account_no, b.available_balance, e.balance_after
FROM account_balance b
LEFT JOIN (
  SELECT tenant_id, account_no, balance_after,
         ROW_NUMBER() OVER (PARTITION BY tenant_id, account_no ORDER BY id DESC) rn
  FROM account_entry
) e ON e.tenant_id=b.tenant_id AND e.account_no=b.account_no AND e.rn=1
WHERE b.available_balance <> IFNULL(e.balance_after, b.available_balance);
```

---

## 8. 如何复现验证

```bash
# 1. 启动 MySQL + 应用（Flyway 自动建表灌数）
SPRING_PROFILES_ACTIVE=mysql ACCOUNT_DB_PASSWORD=pay_account \
  java -jar pay-account-app/target/pay-account-app-1.0.0-SNAPSHOT.jar

# 2. 执行压测（可选，产生更多样本）
cd pay-account-benchmark && ACCOUNT_DB_PASSWORD=pay_account ./run-benchmark.sh

# 3. 在 MySQL 中执行第 5.7 节 SQL
docker exec mysql8 mysql -upay_account -ppay_account pay_account -e "..."
```

---

## 9. 附录：关键代码索引

| 组件 | 路径 |
|------|------|
| 过账引擎 | `pay-account-core/.../PostingEngine.java` |
| 总账过账 | `pay-account-ledger/.../DefaultLedgerPoster.java` |
| 借贷校验 | `pay-account-ledger/.../DebitCreditBalanceValidator.java` |
| CAS SQL | `pay-account-domain/.../AccountBalanceMapper.java` |
| 试算平衡 | `pay-account-core/.../AccountQueryServiceImpl.java` |
| 表结构 | `pay-account-app/.../db/migration/V1__init_schema.sql` |
| 种子数据 | `pay-account-app/.../db/migration/V2__seed_data.sql` |
| 科目常量 | `pay-account-ledger/.../rule/SubjectCodes.java` |

---

**文档结论：** 在 RECHARGE / PAY 两个已实现场景下，账务记录遵循复式记账原则，子账余额变动可追溯、总账借贷平衡，且已在真实压测数据上通过 SQL 校验。**账务记录逻辑正确。**
