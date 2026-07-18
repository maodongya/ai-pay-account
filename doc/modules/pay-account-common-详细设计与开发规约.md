# pay-account-common — 详细设计与开发规约

> 版本：V1.0 | 模块：pay-account-common | 类型：公共基础层

---

## 一、模块定位

| 项 | 说明 |
|----|------|
| **职责** | 全项目共享的领域语言、枚举字典、错误码、金额/账户号工具、分片常量 |
| **不负责** | 业务逻辑、数据库访问、HTTP/MQ |
| **依赖** | 仅 Spring Boot Starter、Redis（可选）、Jackson |
| **被依赖** | 所有其他子模块 |

---

## 二、包结构

```
com.payment.account.common
├── enums/           # 领域枚举（与总体设计第5章对齐）
├── exception/       # AccountErrorCode、BizException
├── model/           # ApiResponse 等通用模型
├── util/            # MoneyUtils、AccountNoGenerator、SeqGenerator
├── shard/           # ShardConstants、ShardRouter
├── constants/       # Redis Key、默认币种等
└── metrics/         # 业务指标名常量（Phase 2）
```

---

## 三、核心类设计

### 3.1 枚举（已实现）

| 类 | 说明 | 对应总体设计 |
|----|------|-------------|
| `OwnerType` | 平台/商户/用户/代理/合伙人 | §2.1 |
| `AccountType` | 101~303 账户类型 | §2.2 |
| `BizType` | 充值/支付/退款/结算等 | §5.2 |
| `AccountEntryDirection` | 业务账 IN/OUT | §5.2 |
| `LedgerDirection` | 总账 DEBIT/CREDIT | §3.1 |
| `TxnStatus` | INIT/SUCCESS/FAILED | §5.2 |
| `OwnerStatus` | FROZEN/NORMAL/CLOSED | §5.2 |

**规约：**
- 枚举必须提供 `getCode()` 与 `fromCode(int)`（需要反向解析时）
- 数据库存储使用 `int code`，禁止存枚举名
- 新增枚举值必须同步更新总体设计文档与 DDL 注释

### 3.2 错误码 AccountErrorCode

| 码段 | 含义 |
|------|------|
| 0 | 成功 |
| 10001~10004 | 账户/主体 |
| 11001~11004 | 账务事务 |
| 13001~13002 | 总账/ERP |

**规约：**
- 禁止在业务模块自定义 HTTP 状态码表达业务错误，统一用 `ApiResponse.code`
- `BizException` 只携带 `AccountErrorCode`，detail 放 message 后缀

### 3.3 MoneyUtils

```java
// 所有金额入库前必须 normalize
BigDecimal amount = MoneyUtils.normalize(raw);
MoneyUtils.assertPositive(amount);  // 支付/入账场景
MoneyUtils.assertNonNegative(balance); // 余额校验
```

**规约：**
- 禁止使用 `double`/`float`
- 舍入模式统一 `HALF_UP`，scale=2
- 比例计算在业务层完成后再 normalize

### 3.4 AccountNoGenerator

格式：`{ownerType(2)}{accountType(3)}{ownerId(12)}{currency(3)}`

**规约：**
- 账户号只通过 Generator 生成，禁止手工拼接
- ownerId 超过 12 位需升级格式（Phase 2 预留）

### 3.5 ShardConstants

```java
int shard = ShardConstants.shardOf(ownerId); // ownerId % 16
```

---

## 四、开发规约

### 4.1 代码规范

| 规则 | 说明 |
|------|------|
| 无 Spring Web 依赖 | common 不得引入 spring-web |
| 无数据库依赖 | 不得引入 MyBatis/JDBC |
| 工具类 | `final class` + 私有构造器 |
| 线程安全 | 工具方法无状态 |
| 测试 | 每个 util/enums 必须有单元测试 |

### 4.2 变更流程

1. 新增枚举/错误码 → 更新总体设计 §5 / 附录 A
2. PR 必须说明是否影响 ai-pay-settle 对接
3. 禁止删除已发布的错误码（只能标记 deprecated）

### 4.3 禁止事项

- 禁止在 common 写 `@Service` / `@Repository`
- 禁止 common 依赖 api/domain/core
- 禁止硬编码魔法数字，必须使用枚举

---

## 五、Phase 2 扩展

| 类 | 说明 |
|----|------|
| `RedisSeqGenerator` | AC/AE/LE 单号 Redis INCR |
| `AccountRedisKeys` | 分布式锁、幂等 Key 前缀 |
| `AccountBusinessMetrics` | Micrometer 指标名 |
| `NoOpDistributedLock` | 本地开发降级 |

---

*上级文档：[00-模块体系总览.md](../00-模块体系总览.md)*
