# pay-account-domain — 详细设计与开发规约

> 版本：V1.0 | 模块：pay-account-domain | 类型：领域持久化层

---

## 一、模块定位

| 项 | 说明 |
|----|------|
| **职责** | Entity、MyBatis Mapper、Repository 接口及实现、分片路由 |
| **不负责** | 业务编排、HTTP、MQ、总账规则 |
| **依赖** | pay-account-common、MyBatis-Plus、dynamic-datasource |
| **被依赖** | core、ledger、app |

---

## 二、包结构

```
com.payment.account.domain
├── entity/              # 与表一一对应
│   ├── AccountOwnerEntity.java
│   ├── AccountEntity.java
│   ├── AccountBalanceEntity.java
│   ├── AccountTransactionEntity.java
│   ├── AccountEntryEntity.java
│   ├── LedgerEntryEntity.java
│   ├── SubjectEntity.java
│   └── MerchantPayableSuspendEntity.java
├── mapper/              # MyBatis-Plus BaseMapper
├── repository/          # 仓储接口（领域语言）
├── repository/impl/     # 仓储实现
└── route/               # 分片路由服务（Phase 2）
    └── AccountShardRouteService.java
```

---

## 三、实体与表映射

| Entity | 表 | 分片键 |
|--------|-----|--------|
| AccountOwnerEntity | account_owner | owner_id |
| AccountEntity | account | owner_id |
| AccountBalanceEntity | account_balance | account_no → owner_id |
| AccountTransactionEntity | account_transaction | owner_id |
| AccountEntryEntity | account_entry | account_no |
| LedgerEntryEntity | ledger_entry | biz_date（总账库） |
| SubjectEntity | subject | 无 |
| MerchantPayableSuspendEntity | merchant_payable_suspend | merchant_id |

**Entity 规约：**
- 使用 public 字段或 Lombok `@Data`（与 ai-pay-settle 风格一致时可 public 字段）
- 不用 JPA 注解，用 MyBatis-Plus `@TableName` / `@TableId`
- 金额字段 `BigDecimal`，时间 `LocalDateTime`

---

## 四、Repository 设计

### 4.1 接口清单

| Repository | 核心方法 |
|------------|----------|
| `AccountOwnerRepository` | save, findByOwner, updateStatus |
| `AccountRepository` | save, findByAccountNo, listByOwner |
| `AccountBalanceRepository` | findByAccountNo, **updateCas** |
| `AccountTransactionRepository` | save, existsByBizNoAndType, findByBizNo, markSuccess |
| `AccountEntryRepository` | saveBatch, listByTxnNo, listByAccountNo |
| `LedgerEntryRepository` | saveBatch, sumByDateAndDirection |
| `SubjectRepository` | findByCode, listActive |
| `MerchantPayableSuspendRepository` | save, findOpenByMerchant |

### 4.2 CAS 更新（核心）

```java
/**
 * 乐观锁更新余额，返回 false 表示 version 冲突。
 */
boolean updateCas(String accountNo,
                  BigDecimal available,
                  BigDecimal frozen,
                  BigDecimal inTransit,
                  int expectedVersion);
```

SQL 示意：

```sql
UPDATE account_balance
SET available = #{available},
    frozen = #{frozen},
    in_transit = #{inTransit},
    version = version + 1,
    update_time = NOW()
WHERE account_no = #{accountNo}
  AND version = #{expectedVersion}
```

### 4.3 幂等查询

```java
boolean existsByBizNoAndType(String bizNo, int bizType);
```

对应 `account_transaction.uk_biz`。

---

## 五、开发规约

### 5.1 分层规则

| 允许 | 禁止 |
|------|------|
| Repository 封装 Mapper | core 直接注入 Mapper |
| Repository 内简单查询组装 | Repository 内写业务判断 |
| 单表 CRUD | 跨库 JOIN |

### 5.2 事务边界

- **Repository 不开事务**，事务由 core 层 `@Transactional` 控制
- 批量 insert 使用 `saveBatch`，在同一事务内

### 5.3 分库分表

开发环境：单库 `pay_account`（见 app/schema.sql）

生产环境：

| 数据源 | 表 |
|--------|-----|
| pay_account_db | account_* |
| pay_ledger_db | ledger_entry, subject* |
| pay_account_config_db | subject_account_mapping |

使用 `@DS("account")` / `@DS("ledger")` 切换。

### 5.4 命名

| 类型 | 规则 | 示例 |
|------|------|------|
| Entity | XxxEntity | AccountBalanceEntity |
| Mapper | XxxMapper | AccountBalanceMapper |
| Repository | XxxRepository | AccountBalanceRepository |
| Impl | XxxRepositoryImpl | AccountBalanceRepositoryImpl |

### 5.5 测试

- Repository 集成测试使用 H2 + schema.sql
- CAS 冲突场景必须有用例

---

## 六、索引与查询约束

| 场景 | 索引 | 禁止 |
|------|------|------|
| 流水分页 | idx_account_time(account_no, create_time) | 无 account_no 的全表扫 |
| 幂等 | uk_biz(biz_no, biz_type) | — |
| 日终对账 | idx_subject_date | 跨月大范围扫 |

---

*上级文档：[00-模块体系总览.md](../00-模块体系总览.md)*
