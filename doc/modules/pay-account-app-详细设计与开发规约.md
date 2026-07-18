# pay-account-app — 详细设计与开发规约

> 版本：V1.0 | 模块：pay-account-app | 类型：启动与装配层

---

## 一、模块定位

| 项 | 说明 |
|----|------|
| **职责** | Spring Boot 启动、配置文件、数据源、Schema 初始化、Actuator、模块聚合 |
| **不负责** | 业务逻辑（零业务代码，除 Application 与 config） |
| **依赖** | 全部业务模块 |
| **部署** | 可执行 fat jar |

---

## 二、目录结构

```
pay-account-app/
├── pom.xml
└── src/main/
    ├── java/com/payment/account/
    │   ├── PayAccountApplication.java
    │   └── config/
    │       ├── DataSourceConfiguration.java
    │       ├── MybatisPlusConfiguration.java
    │       ├── DatabaseSchemaInitializer.java
    │       └── AccountMetaObjectHandler.java
    └── resources/
        ├── application.yml
        ├── application-mysql.yml
        ├── application-h2.yml
        └── db/
            ├── schema.sql
            └── data-h2.sql          # 演示数据（Phase 2）
```

---

## 三、配置设计

### 3.1 Profile

| Profile | 用途 |
|---------|------|
| `h2` | 本地开发，内存库，默认 |
| `mysql` | 联调/测试环境 |
| `sharding` | 分库分表（Phase 2） |

### 3.2 application.yml 要点

```yaml
server:
  port: 8088

spring:
  application:
    name: pay-account

management:
  endpoints:
    web:
      exposure:
        include: health,info,prometheus
```

### 3.3 数据源（mysql Profile）

```yaml
spring:
  datasource:
    dynamic:
      primary: account
      datasource:
        account:
          url: jdbc:mysql://localhost:3306/pay_account
        ledger:
          url: jdbc:mysql://localhost:3306/pay_ledger
```

---

## 四、组件扫描

```java
@SpringBootApplication(scanBasePackages = "com.payment.account")
public class PayAccountApplication { ... }
```

自动扫描：
- `com.payment.account.core`
- `com.payment.account.ledger`
- `com.payment.account.access`
- `com.payment.account.domain.repository.impl`

---

## 五、Schema 管理

### 5.1 开发环境

- H2：`spring.sql.init.mode=always` + `classpath:db/schema.sql`
- 与 ai-pay-settle 一致，单文件建表

### 5.2 生产环境

- Flyway/Liquibase（Phase 2 引入）
- 禁止依赖 `spring.sql.init` 自动建表

### 5.3 DatabaseSchemaInitializer

可选组件：启动时 log 表数量、校验 subject 种子数据。

---

## 六、构建与部署

### 6.1 打包

```bash
mvn -pl pay-account-app -am package
java -jar pay-account-app/target/pay-account-app-1.0.0-SNAPSHOT.jar
```

### 6.2 Docker（Phase 2）

```dockerfile
FROM eclipse-temurin:17-jre
COPY pay-account-app/target/*.jar app.jar
ENTRYPOINT ["java","-jar","/app.jar"]
```

### 6.3 健康检查

- Liveness: `/actuator/health/liveness`
- Readiness: `/actuator/health/readiness`
- 依赖 DB 连接成功才 READY

---

## 七、开发规约

### 7.1 代码约束

| 允许 | 禁止 |
|------|------|
| `@Configuration` 类 | `@Service` 业务类 |
| 数据源/MyBatis 配置 | Controller |
| 启动类 | 直接写 SQL 业务 |

### 7.2 配置规约

- 敏感信息走环境变量，不进 Git
- 端口默认 8088（settle 用 8080，避免冲突）

### 7.3 日志

```yaml
logging:
  level:
    com.payment.account: INFO
    com.payment.account.core.engine: DEBUG  # 开发环境
```

### 7.4 本地启动

```bash
cd ai-pay-account
mvn -pl pay-account-app -am spring-boot:run

# 验证
curl "http://localhost:8088/api/v1/account/balance?accountNo=022010000000100001CNY"
curl http://localhost:8088/actuator/health
```

---

## 八、与 ai-pay-settle 联调

| 项 | 建议 |
|----|------|
| 部署 | 同进程（未来 monorepo 聚合）或独立服务 |
| 端口 | account 8088 / settle 8080 |
| MQ | 共用 NameServer，Topic 见 pay-account-mq 文档 |
| DB | 开发可同 H2 不同 schema；生产分库 |

---

*上级文档：[00-模块体系总览.md](../00-模块体系总览.md)*
