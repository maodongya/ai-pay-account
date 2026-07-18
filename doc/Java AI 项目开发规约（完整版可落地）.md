# Java 项目开发规约（ai-pay-account 完整版可落地）

> 版本：V2.0 | 日期：2026-07-19 | 项目：ai-pay-account 统一账户账务中心  
> 关联文档：[总体设计](ai-pay-account总体设计.md) · [模块体系总览](00-模块体系总览.md) · [各模块规约](modules/)

---

## 1. 总则

### 1.1 目的

统一 **ai-pay-account** 及关联支付账务模块的 Java 开发标准，规范账户开户、余额变更、复式记账、MQ/HTTP 接入、与 **ai-pay-settle** 协作等核心场景的代码实现，保障系统的**资金正确性、幂等可重放、可维护性、可观测性、安全合规、可维护性（每行代码都必须加中文注释）**，并指导 AI 辅助工具（Cursor 等）在本项目内生成可合并、可上线的代码。

### 1.2 适用范围

| 范围 | 说明 |
|------|------|
| **必适用** | `ai-pay-account` 全部 Maven 子模块 |
| **参考适用** | `ai-pay-settle` 对接账户中心的改造代码 |
| **AI 生成代码** | 凡由 AI 生成/修改的本项目 Java、SQL、配置，均须符合本规约 |

### 1.3 核心原则（支付账务四条铁律）

1. **资金不错**：余额变更必须经过 `PostingEngine`，禁止绕过引擎直接改库
2. **状态可追溯**：每笔变动有 `account_transaction` + `account_entry` + `ledger_entry`
3. **幂等可重放**：`biz_no + biz_type` 唯一，重复请求返回相同结果
4. **人机协同**：异常可补偿、可告警、可人工介入，禁止 silent fail

### 1.4 与模块文档的关系

| 文档类型 | 路径 | 用途 |
|----------|------|------|
| 总体设计 | `doc/ai-pay-account总体设计.md` | 架构、数据模型、业务流程 |
| 模块体系 | `doc/00-模块体系总览.md` | 依赖关系、包命名 |
| 模块规约 | `doc/modules/pay-account-*-详细设计与开发规约.md` | 单模块详细设计 |
| **本文档** | `doc/Java AI 项目开发规约（完整版可落地）.md` | **跨模块统一开发标准 + AI 编码约束** |

---

## 2. 技术栈与工程规范

### 2.1 统一技术栈

| 组件 | 版本 | 说明 |
|------|------|------|
| Java | 17 | LTS，`maven-compiler release=17` |
| Spring Boot | 3.2.x | 父 POM 统一管理 |
| MyBatis-Plus | 3.5.7 | ORM，乐观锁插件 |
| MySQL / H2 | 8.0 / 内存 | 开发 H2，生产 MySQL |
| Redis | 7 | 单号、分布式锁、幂等（Phase 2） |
| RocketMQ | 5.x | 与 settle 协作（Phase 2） |
| Jackson | Boot 管理 | JSON 序列化，**禁止 FastJSON** |
| 金额 | `BigDecimal` | **禁止 double/float** |

**禁止随意引入**：FastJSON、Gson、Executors 默认线程池、JPA（本项目用 MyBatis-Plus）。

### 2.2 Maven 模块结构（强制）

```
pay-account/
├── pay-account-common      # 枚举、错误码、工具，无业务依赖
├── pay-account-api         # 接口 + DTO，无实现
├── pay-account-domain      # Entity、Mapper、Repository
├── pay-account-mq          # Topic、消息体、Producer 封装
├── pay-account-core        # PostingEngine、场景编排
├── pay-account-ledger      # 总账、科目、ERP
├── pay-account-access      # Controller、Consumer、异常处理
└── pay-account-app         # 启动、配置、Schema
```

### 2.3 模块依赖铁律

```mermaid
flowchart LR
  access --> core --> ledger
  core --> domain --> common
  api --> common
```

| 规则 | 说明 |
|------|------|
| R1 | `common`、`api` 不得依赖 core/domain/access |
| R2 | `domain` 不得依赖 core/ledger/access |
| R3 | `access` 不得直接注入 Mapper，只调 Service |
| R4 | 跨模块协作通过 `pay-account-api` 接口 |
| R5 | 禁止循环依赖 |

### 2.4 包命名（强制）

根包：`com.payment.account`

| 模块 | 包前缀 | 示例子包 |
|------|--------|----------|
| common | `.common` | `enums` `exception` `util` `shard` |
| api | `.api` | `service` `dto` |
| domain | `.domain` | `entity` `mapper` `repository` `repository.impl` |
| core | `.core` | `engine` `scenario` `service.impl` |
| ledger | `.ledger` | `service` `erp` `reconcile` |
| access | `.access` | `controller` `consumer` `handler` |
| app | `.` | `config` |

---

## 3. 分层与职责规范

### 3.1 分层定义

| 层级 | 位置 | 职责 | 禁止 |
|------|------|------|------|
| L1 接入 | access | 参数校验、协议转换、调用 Service | 业务逻辑、CAS、Mapper |
| L2 应用 | core / ledger | 场景编排、PostingEngine、总账生成 | HTTP、直接暴露 Mapper |
| L3 领域持久化 | domain | CRUD、CAS SQL、Repository | 业务判断、@Transactional 编排 |
| L4 契约 | api | 接口、DTO | 实现类 |
| L5 公共 | common | 枚举、工具 | Spring 业务 Bean |

### 3.2 典型调用链

```
HTTP/MQ → access.controller / consumer
       → core.AccountTxnService / scenario
       → core.PostingEngine
       → domain.repository + ledger.LedgerPoster
       → 同一 @Transactional 提交
```

### 3.3 Controller 规约

```java
// ✅ 正确：薄 Controller
@PostMapping("/recharge")
public ApiResponse<TxnResult> recharge(@Valid @RequestBody RechargeRequest req) {
    return ApiResponse.ok(txnService.recharge(req.getBizNo(), req.getUserId(), req.getAmount()));
}

// ❌ 错误：Controller 内写 CAS、Mapper、事务
```

### 3.4 Repository 规约

- Repository **不开事务**，事务边界在 `PostingEngine` 或 Scenario
- 仅封装单表或同库多表 CRUD
- CAS 更新返回 `boolean`，由 core 决定是否重试

---

## 4. 命名规范

### 4.1 Java 类命名

| 类型 | 规则 | 示例 |
|------|------|------|
| Service 接口 | `XxxService` | `AccountTxnService` |
| Service 实现 | `XxxServiceImpl` | 放 core 或 ledger |
| 场景编排 | `XxxScenario` | `MerchantSettleScenario` |
| 引擎 | `XxxEngine` | `PostingEngine` |
| Repository | `XxxRepository` | `AccountBalanceRepository` |
| Repository 实现 | `XxxRepositoryImpl` | |
| Entity | `XxxEntity` | `AccountBalanceEntity` |
| Mapper | `XxxMapper` | MyBatis-Plus |
| Controller | `XxxController` | |
| Consumer | `XxxConsumer` | `AccountCreditConsumer` |
| 请求 DTO | `XxxRequest` | `OpenAccountRequest` |
| 响应 DTO | `XxxDTO` / `XxxResult` | `BalanceDTO`, `TxnResult` |

### 4.2 数据库命名

| 项 | 规则 |
|----|------|
| 表名 | 小写蛇形：`account_balance` |
| 字段 | 小写蛇形：`before_avail` |
| 索引 | `uk_` 唯一 / `idx_` 普通 |
| 单号 | `AC` 账务事务 / `AE` 业务分录 / `LE` 总账分录 |

### 4.3 枚举与存储

- Java 枚举：`OwnerType`、`AccountType`、`BizType` 等（见 common）
- 数据库存 **int code**，禁止存枚举名字符串
- 新增枚举值须同步：common 枚举 + 总体设计 + DDL 注释

---

## 5. 支付账务核心业务规约（强制）

### 5.1 金额处理

```java
// 所有金额入库前 normalize
BigDecimal amount = MoneyUtils.normalize(raw);
MoneyUtils.assertPositive(amount);      // 支付、入账
MoneyUtils.assertNonNegative(balance);  // 余额校验
```

| 规则 | 说明 |
|------|------|
| 类型 | 仅 `BigDecimal` |
| 精度 | `DECIMAL(18,2)`，舍入 `HALF_UP` |
| 比较 | 使用 `compareTo`，禁止 `equals` 比较不同 scale |
| 尾差 | 多方分润尾差归商户（与 settle 对齐） |

### 5.2 账户号生成

```java
String accountNo = AccountNoGenerator.generate(ownerType, accountType, ownerId, "CNY");
```

禁止手工拼接账户号。

### 5.3 幂等（强制）

| 场景 | 幂等键 | 存储 |
|------|--------|------|
| 账务事务 | `biz_no + biz_type` | `account_transaction.uk_biz` |
| MQ 消费 | 同上 | 依赖 Service 层 |
| HTTP | `Request-Id` 可选 | Redis SETNX 24h（Phase 2） |

**行为约定：**

- 已成功事务 → 返回 `TxnResult.idempotent(...)`，**不抛异常**
- MQ 消费幂等失败 → ACK，避免无限重试

### 5.4 余额 CAS 更新

```java
// 乐观锁重试 3 次，间隔 10/20/40ms
for (int i = 0; i < 3; i++) {
    AccountBalanceEntity bal = balanceRepo.findByAccountNo(accountNo);
    // 计算 newAvail, newFrozen, newInTransit
    MoneyUtils.assertNonNegative(newAvail);
    if (balanceRepo.updateCas(accountNo, newAvail, newFrozen, newInTransit, bal.version)) {
        return;
    }
}
throw new BizException(AccountErrorCode.CONCURRENT_UPDATE);
```

| 规则 | 说明 |
|------|------|
| 多账户事务 | 按 `accountNo` **字典序** 依次 CAS，防死锁 |
| 不变量 | `available >= 0`，`frozen >= 0`，`in_transit >= 0` |
| 热点账户 | 可选 Redis 锁 `lock:account:{accountNo}` |

### 5.5 PostingEngine（强制入口）

**所有余额变更必须经过 PostingEngine**，流程：

1. 幂等检查 `bizNo + bizType`
2. 校验业务账与总账借贷平衡
3. `insert account_transaction (INIT)`
4. 排序后 CAS 更新余额 + 写 `account_entry`
5. 写 `ledger_entry`
6. `mark SUCCESS`

禁止在 Scenario 外直接 `update account_balance`。

### 5.6 复式记账

| 层级 | 表 | 面向 |
|------|-----|------|
| 业务账 | `account_entry` | 产品/商户/用户 |
| 总账 | `ledger_entry` | 财务/ERP |

同一 `txn_no` 下：`sum(借方) = sum(贷方)`，否则拒绝提交。

### 5.7 事务边界

```java
@Transactional(rollbackFor = Exception.class)
public TxnResult post(PostingContext ctx) { ... }
```

| 允许 | 禁止 |
|------|------|
| 单库本地事务 | 事务内 HTTP 调用 ERP/银行 |
| core 协调 ledger 同库写入 | 跨库强一致（用 MQ + 补偿） |

---

## 6. 数据库开发规约

### 6.1 Schema 管理

| 环境 | 方式 |
|------|------|
| 开发 H2 | `pay-account-app/src/main/resources/db/schema.sql` |
| 生产 | Flyway/Liquibase（Phase 2），禁止 init 自动建表 |

### 6.2 表设计约束

- 金额字段：`DECIMAL(18,2) NOT NULL`
- 时间字段：`DATETIME`，语义 **Asia/Shanghai**
- 必备字段：`create_time`；可变表加 `update_time`
- 乐观锁：`account_balance.version INT NOT NULL DEFAULT 0`

### 6.3 查询约束

| 场景 | 要求 |
|------|------|
| 流水分页 | 必须带 `account_no` + 时间范围 |
| 日终对账 | 按 `biz_date` 分区/索引 |
| 禁止 | 无分片键的全表扫描 |

### 6.4 分库分表（生产）

| 表 | 分片键 |
|----|--------|
| account_* | `owner_id % 16` |
| ledger_entry | `biz_date` 按月分区 |

---

## 7. API 与 MQ 规约

### 7.1 统一响应

```json
{
  "code": 0,
  "message": "success",
  "data": {},
  "traceId": "abc123",
  "timestamp": "2026-07-19T12:00:00Z"
}
```

使用 `ApiResponse.ok(data)` / `ApiResponse.fail(code, message)`。

### 7.2 错误码段

| 码段 | 含义 | 枚举 |
|------|------|------|
| 0 | 成功 | |
| 10001~10004 | 账户/主体 | `AccountErrorCode` |
| 11001~11004 | 账务事务 | `AccountErrorCode` |
| 13001~13002 | 总账/ERP | `AccountErrorCode` |

### 7.3 HTTP 路径

| 前缀 | 用途 | 鉴权 |
|------|------|------|
| `/api/v1/account/**` | 开户、查询 | 用户/运营 JWT |
| `/api/v1/wallet/**` | 充值、支付、退款 | 用户 JWT |
| `/api/v1/merchant/**` | 清算入账、冻结 | 内部 Token / mTLS |

### 7.4 MQ Topic

| Topic | 生产者 | 消费者 |
|-------|--------|--------|
| `account_credit_topic` | ai-pay-settle | account-access |
| `account_debit_topic` | ai-pay-settle | account-access |
| `account_settle_op_topic` | ai-pay-settle | account-access |

消费规约：委托 `AccountTxnService`，不在 Consumer 内写幂等表逻辑。

---

## 8. 异常处理规约

### 8.1 异常分类

| 类型 | 处理 | 示例 |
|------|------|------|
| BizException | 转 ApiResponse，业务码 | 余额不足 |
| 参数校验 | 11004 | `@Valid` 失败 |
| 系统异常 | 500，日志 ERROR，消息泛化 | NPE |

### 8.2 GlobalExceptionHandler（access 模块）

```java
@ExceptionHandler(BizException.class)
public ApiResponse<Void> handleBiz(BizException ex) {
    return ApiResponse.fail(ex.getErrorCode().getCode(), ex.getMessage());
}
```

### 8.3 禁止

- 禁止吞异常
- 禁止将堆栈返回前端
- 禁止用异常做正常流程控制（幂等应返回 Result）

---

## 9. 日志与可观测性

### 9.1 强制日志字段（写操作）

| 字段 | 说明 |
|------|------|
| traceId | 链路追踪 |
| bizNo | 外部单号 |
| bizType | 业务类型 |
| txnNo | 账务事务号 |
| accountNo | 涉及账户（可多个） |
| amount | 变动金额 |
| ownerId | 分片键 |

### 9.2 日志分级

| 级别 | 场景 |
|------|------|
| INFO | 记账成功、开户成功 |
| WARN | 幂等命中、CAS 重试、挂账 |
| ERROR | 记账失败、借贷不平、对账差异 |

### 9.3 敏感信息

| 禁止 log | 允许 log |
|----------|----------|
| 完整银行卡号 | 商户 ID、账户号、金额 |
| 用户身份证 | bizNo、txnNo |

### 9.4 监控指标（Micrometer）

| 指标 | 说明 |
|------|------|
| `account_posting_total` | 记账次数 |
| `account_posting_fail` | 记账失败 |
| `account_cas_conflict` | CAS 冲突 |
| `account_trial_unbalanced` | 试算不平 |

---

## 10. 安全规约

| 项 | 要求 |
|----|------|
| 内部 API | `X-Internal-Token` 或 mTLS |
| 调账 ADJUST | 双人审批 + 审计日志 |
| 密钥 | 环境变量 / 配置中心，禁止进 Git |
| /sql | 禁止拼接，MyBatis `#{}` |

---

## 11. 测试规约

### 11.1 必测场景

| 模块 | 用例 |
|------|------|
| core | 幂等重放、CAS 并发、借贷不平拒绝、余额不足 |
| ledger | 分录生成、试算平衡 |
| domain | CAS SQL、uk_biz 冲突 |
| access | Controller 参数校验、异常映射 |

### 11.2 测试分层

| 类型 | 工具 | 范围 |
|------|------|------|
| 单元测试 | JUnit 5 | util、validator、ledger poster |
| 集成测试 | @SpringBootTest + H2 | Repository、PostingEngine |
| 接口测试 | MockMvc | Controller |

### 11.3 覆盖率目标

- core.engine / scenario：**行覆盖 ≥ 80%**
- 资金相关路径：**必有用例**

---

## 12. AI 辅助开发规约

> 本章约束 Cursor、Copilot 等 AI 在本项目内生成代码的行为，避免「能跑但不符合账务规范」的代码合入。

### 12.1 AI 生成前必读本节 + 模块规约

AI 执行任务前须加载上下文：

1. 本文档
2. `doc/ai-pay-account总体设计.md`
3. 目标模块的 `doc/modules/pay-account-*-详细设计与开发规约.md`

### 12.2 AI 必须遵守

| # | 规则 |
|---|------|
| A1 | 余额变更必须经 `PostingEngine`，禁止 Controller/Consumer 直接改 balance |
| A2 | 金额用 `BigDecimal` + `MoneyUtils` |
| A3 | 写操作必须幂等（`biz_no + biz_type`） |
| A4 | 新类放入正确 Maven 模块，禁止跨模块乱依赖 |
| A5 | 禁止 `double`、FastJSON、默认线程池 |
| A6 | 改动最小化，不重构无关代码 |
| A7 | 新增枚举/错误码同步 common + 文档 |
| A8 | 禁止硬编码账户号、科目号（用枚举或配置表） |

### 12.3 AI 禁止生成

- 无事务的余额扣减
- 无幂等的写接口
- access 层直接注入 Mapper
- 跳过 ledger 的单边账
- 含真实密钥、卡号的示例数据
- 空 catch 块

### 12.4 AI 交付检查清单

提交前自检（AI 与用户均需确认）：

- [ ] `mvn clean compile` 通过
- [ ] 写操作有幂等键与唯一索引
- [ ] CAS 更新有 version 与重试
- [ ] 借贷分录平衡
- [ ] 异常用 `BizException` + `AccountErrorCode`
- [ ] 无跨模块循环依赖
- [ ] 敏感字段未写 log

### 12.5 Prompt 建议（给开发者）

向 AI 描述任务时建议包含：

```
项目：ai-pay-account
模块：pay-account-core
任务：实现 PostingEngine.post(PostingContext)
约束：遵循 doc/Java AI 项目开发规约 V2.0 第 5、12 章
参考：doc/modules/pay-account-core-详细设计与开发规约.md
```

---

## 13. 代码质量与交付

| 项 | 要求 |
|----|------|
| 编译 | `mvn clean compile` 零错误 |
| 格式 | 与现有类风格一致（缩进、命名） |
| 注释 | 仅非 obvious 业务逻辑；禁止逐行翻译式注释 |
| 文档 | 新 BizType/接口须更新 api 模块规约 |
| PR | 说明资金路径、幂等键、是否影响 settle |

---

## 14. 禁止行为清单（红线）

| # | 禁止项 |
|---|--------|
| 1 | 绕过 PostingEngine 直接 UPDATE balance |
| 2 | 使用 float/double 做金额 |
| 3 | 无幂等键的写接口 / MQ 消费 |
| 4 | access 层注入 Mapper |
| 5 | 事务内调用外部 HTTP |
| 6 | 借贷不平仍提交 |
| 7 | 负余额不拦截 |
| 8 | 明文 log 银行卡号 |
| 9 | 硬编码密钥、科目、账户号 |
| 10 | 引入 FastJSON 或循环模块依赖 |

---

## 15. 附录：落地代码模板

> 以下模板严格匹配本项目规约，AI 生成代码时应优先复用结构与命名。

### 15.1 PostingEngine 核心骨架

```java
@Service
public class PostingEngine {

    private final AccountTransactionRepository txnRepo;
    private final AccountBalanceRepository balanceRepo;
    private final AccountEntryRepository entryRepo;
    private final LedgerEntryRepository ledgerRepo;

    @Transactional(rollbackFor = Exception.class)
    public TxnResult post(PostingContext ctx) {
        if (txnRepo.existsByBizNoAndType(ctx.getBizNo(), ctx.getBizType().getCode())) {
            AccountTransactionEntity existing = txnRepo.findByBizNo(ctx.getBizNo()).orElseThrow();
            return TxnResult.idempotent(existing.txnNo, ctx.getBizNo());
        }
        PostingValidator.validateBalanced(ctx);
        String txnNo = seqGenerator.nextTxnNo();
        txnRepo.createInit(txnNo, ctx);
        List<AccountEntryDraft> sorted = ctx.getAccountEntries().stream()
                .sorted(Comparator.comparing(AccountEntryDraft::getAccountNo))
                .toList();
        for (AccountEntryDraft draft : sorted) {
            balanceUpdater.applyEntry(txnNo, draft);
        }
        ledgerRepo.saveBatch(ctx.getLedgerEntries(), txnNo);
        txnRepo.markSuccess(txnNo);
        return TxnResult.success(txnNo, ctx.getBizNo());
    }
}
```

### 15.2 场景编排模板

```java
@Component
public class MerchantSettleScenario {

    private final PostingEngine postingEngine;
    private final LedgerPoster ledgerPoster;

    public TxnResult credit(String bizNo, Long merchantId, BigDecimal amount, BigDecimal platformFee) {
        MoneyUtils.assertPositive(amount);
        PostingContext ctx = buildCreditContext(bizNo, merchantId, amount, platformFee);
        ctx.setLedgerEntries(ledgerPoster.buildEntries(ctx));
        return postingEngine.post(ctx);
    }
}
```

### 15.3 Repository CAS 模板

```java
@Override
public boolean updateCas(String accountNo, BigDecimal available, BigDecimal frozen,
                         BigDecimal inTransit, int expectedVersion) {
    return balanceMapper.update(null, Wrappers.<AccountBalanceEntity>lambdaUpdate()
            .set(AccountBalanceEntity::available, available)
            .set(AccountBalanceEntity::frozen, frozen)
            .set(AccountBalanceEntity::inTransit, inTransit)
            .setSql("version = version + 1")
            .eq(AccountBalanceEntity::accountNo, accountNo)
            .eq(AccountBalanceEntity::version, expectedVersion)) > 0;
}
```

### 15.4 统一 API 响应

```java
@RestController
@RequestMapping("/api/v1/wallet")
public class WalletController {

    private final AccountTxnService txnService;

    @PostMapping("/pay")
    public ApiResponse<TxnResult> pay(@Valid @RequestBody PayRequest req) {
        TxnResult result = txnService.pay(req.getBizNo(), req.getUserId(), req.getMerchantId(), req.getAmount());
        return ApiResponse.ok(result);
    }
}
```

### 15.5 MQ Consumer 模板

```java
@RocketMQMessageListener(topic = AccountMqTopics.ACCOUNT_CREDIT, consumerGroup = "pay-account-credit-group")
public class AccountCreditConsumer implements RocketMQListener<AccountCreditMessage> {

    private final AccountTxnService txnService;

    @Override
    public void onMessage(AccountCreditMessage msg) {
        txnService.creditMerchantSettle(
                msg.getBizNo(), msg.getMerchantId(), msg.getAmount(), msg.getPlatformFee());
    }
}
```

### 15.6 BizException 使用

```java
if (balance.available.compareTo(amount) < 0) {
    throw new BizException(AccountErrorCode.INSUFFICIENT_BALANCE);
}
```

---

## 16. 附录：与 ai-pay-settle 协作 checklist

| 步骤 | 负责方 | 动作 |
|------|--------|------|
| 清分完成 | settle | 发 `account_credit_topic` |
| 入账 | account | 幂等 `creditMerchantSettle` |
| 提现冻结 | settle | `account_settle_op_topic` FREEZE |
| 打款成功 | settle | DEDUCT |
| 打款失败 | settle | UNFREEZE |
| 日终 | account | 试算平衡 + 与 settle 流水对账 |

---

## 17. 版本记录

| 版本 | 日期 | 说明 |
|------|------|------|
| V1.0 | — | 通用 Java AI/LLM 项目规约（原稿） |
| V2.0 | 2026-07-19 | 重写为 ai-pay-account 支付账务规约；保留第 12 章 AI 辅助编码约束；替换附录为 PostingEngine/CAS 模板 |

---

*文档结束 — 开发、Review、AI 生成代码均须以 V2.0 为准*
