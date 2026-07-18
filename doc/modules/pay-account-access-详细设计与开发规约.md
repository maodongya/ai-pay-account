# pay-account-access — 详细设计与开发规约

> 版本：V1.0 | 模块：pay-account-access | 类型：服务接入层

---

## 一、模块定位

| 项 | 说明 |
|----|------|
| **职责** | REST API、MQ Consumer、参数校验、鉴权（Phase 2）、全局异常、请求日志 |
| **不负责** | 记账核心逻辑、直接访问 Mapper |
| **依赖** | api、core、ledger、domain、mq |
| **被依赖** | app |

**设计原则：** Controller/Consumer 只做协议转换，一行调用 Service，不写业务逻辑。

---

## 二、包结构

```
com.payment.account.access
├── controller/
│   ├── AccountController.java       # 账户查询
│   ├── WalletController.java        # 用户充值/支付/退款
│   ├── MerchantSettleController.java # 商户入账（内部 API）
│   └── LedgerConsoleController.java # 运营试算（Phase 2）
├── consumer/
│   ├── AccountCreditConsumer.java
│   ├── AccountDebitConsumer.java
│   └── AccountSettleOpConsumer.java
├── handler/
│   └── GlobalExceptionHandler.java
├── filter/
│   └── TraceIdFilter.java           # Phase 2
└── converter/
    └── AccountDtoConverter.java     # HTTP VO ↔ api DTO
```

---

## 三、HTTP API 设计

### 3.1 路由规划

| 方法 | 路径 | Controller | 调用 Service |
|------|------|------------|--------------|
| POST | `/api/v1/account/open` | AccountController | AccountService.openAccount |
| GET | `/api/v1/account/balance` | AccountController | AccountService.getBalance |
| GET | `/api/v1/account/list` | AccountController | AccountService.listAccounts |
| GET | `/api/v1/account/entries` | AccountController | AccountQueryService |
| POST | `/api/v1/wallet/recharge` | WalletController | AccountTxnService.recharge |
| POST | `/api/v1/wallet/pay` | WalletController | AccountTxnService.pay |
| POST | `/api/v1/wallet/refund` | WalletController | AccountTxnService.refund |
| POST | `/api/v1/merchant/settle/credit` | MerchantSettleController | creditMerchantSettle |
| POST | `/api/v1/merchant/settle/freeze` | MerchantSettleController | freezeForWithdraw |
| POST | `/api/v1/merchant/settle/deduct` | MerchantSettleController | deductFrozen |
| POST | `/api/v1/merchant/settle/unfreeze` | MerchantSettleController | unfreeze |

### 3.2 统一响应

```java
return ApiResponse.ok(data);
// 异常由 GlobalExceptionHandler 转 ApiResponse.fail
```

### 3.3 内部 API 安全

商户结算类接口 `/api/v1/merchant/**`：
- Phase 1：仅内网 + `X-Internal-Token`
- Phase 2：mTLS + 服务账号

---

## 四、MQ Consumer 设计

### 4.1 AccountCreditConsumer

```java
@RocketMQMessageListener(
    topic = AccountMqTopics.ACCOUNT_CREDIT,
    consumerGroup = "pay-account-credit-group"
)
public class AccountCreditConsumer implements RocketMQListener<AccountCreditMessage> {
    @Override
    public void onMessage(AccountCreditMessage msg) {
        txnService.creditMerchantSettle(
            msg.getBizNo(), msg.getMerchantId(),
            msg.getAmount(), msg.getPlatformFee());
    }
}
```

### 4.2 消费规约

| 规则 | 说明 |
|------|------|
| 幂等 | 依赖 Service 层，Consumer 不自己做 SETNX |
| 异常 | BizException 可 ACK；系统异常触发重试 |
| 日志 | 入参 log bizNo/merchantId，不 log 敏感信息 |

---

## 五、GlobalExceptionHandler

| 异常 | code |
|------|------|
| BizException | errorCode.getCode() |
| MethodArgumentNotValidException | 11004 |
| IllegalArgumentException | 11004 |
| Exception | 500 + 通用消息（不暴露堆栈） |

---

## 六、开发规约

### 6.1 Controller 规约

```java
// ✅ 正确
@PostMapping("/recharge")
public ApiResponse<TxnResult> recharge(@Valid @RequestBody RechargeRequest req) {
    return ApiResponse.ok(txnService.recharge(req.getBizNo(), req.getUserId(), req.getAmount()));
}

// ❌ 禁止：Controller 内写 CAS、Mapper
```

### 6.2 VO 与 DTO

- HTTP 请求体用 `XxxRequest`（可在 access 或 api）
- 对外暴露优先用 api 模块 DTO，避免重复定义

### 6.3 校验

- 使用 `@Valid` + Jakarta Validation
- 金额 > 0 在 Service 层二次校验

### 6.4 测试

- Controller：`@WebMvcTest` + Mock Service
- Consumer：`@SpringBootTest` + 嵌入式 MQ 或 LocalMq

### 6.5 禁止

- 禁止 access 注入 Mapper
- 禁止 access 写 `@Transactional` 业务事务（事务在 core）

---

*上级文档：[00-模块体系总览.md](../00-模块体系总览.md)*
