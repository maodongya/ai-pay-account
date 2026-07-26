# ai-pay-account Grafana 监控

Prometheus + Grafana 监控栈，覆盖 **JVM**、**Dubbo RPC**、**HTTP Gateway**、**过账业务指标** 与 **HikariCP**。

## 架构

```
pay-account-app (:8088)  ──/actuator/prometheus──┐
                                                  ├── Prometheus (:9090) ── Grafana (:3000)
pay-account-gateway (:8080) ──/actuator/prometheus┘
```

## 指标来源

| 类别 | 端点 | 主要指标 |
|------|------|----------|
| JVM | `/actuator/prometheus` | `jvm_memory_*`, `jvm_gc_*`, `jvm_threads_*`, `process_cpu_usage` |
| Dubbo Provider | pay-account-app | `dubbo_provider_*`（QPS、RT、失败、超时、线程池） |
| Dubbo Consumer | pay-account-gateway | `dubbo_consumer_*` |
| HTTP Gateway | pay-account-gateway | `http_server_requests_*`, `account_gateway_rate_limit_*` |
| 过账业务 | pay-account-app | `account_posting_*`, `account_balance_concurrent_conflict_*` |
| 数据库连接池 | pay-account-app | `hikaricp_*` |

## 接入已有 Docker 监控栈（pay-prometheus / pay-grafana）

若已启动 `ai-pay-settle` 项目的监控栈（`pay-prometheus`、`pay-grafana`），在以下文件中增加 scrape job：

`ai-pay-settle/docs/docker/monitoring/prometheus/prometheus.yml`

```yaml
  - job_name: pay-account-provider
    metrics_path: /actuator/prometheus
    scrape_interval: 10s
    scrape_timeout: 5s
    static_configs:
      - targets: ["host.docker.internal:8088"]
        labels:
          application: pay-account
          service: provider
          env: local

  - job_name: pay-account-gateway
    metrics_path: /actuator/prometheus
    scrape_interval: 10s
    scrape_timeout: 5s
    static_configs:
      - targets: ["host.docker.internal:8080"]
        labels:
          application: pay-account-gateway
          service: gateway
          env: local
```

重载 Prometheus：

```bash
curl -X POST http://127.0.0.1:9090/-/reload
```

Grafana Dashboard 复制到共享目录：

```bash
cp deploy/monitoring/grafana/dashboards/ai-pay-account.json \
  ../ai-pay-settle/docs/docker/monitoring/grafana/dashboards/pay-account-overview.json
```

Grafana: http://127.0.0.1:3000 → Dashboard **ai-pay-account Monitoring**

## 快速启动

### 1. 启动应用（需暴露 Actuator）

```bash
# Provider（默认 8088）
mvn -pl pay-account-app -am spring-boot:run -Dspring-boot.run.profiles=mysql

# Gateway（默认 8080，可选）
mvn -pl pay-account-gateway spring-boot:run
```

验证指标端点：

```bash
curl -s http://127.0.0.1:8088/actuator/prometheus | head
curl -s http://127.0.0.1:8080/actuator/prometheus | head
```

### 2. 启动监控栈

```bash
chmod +x deploy/monitoring/start-monitoring.sh
./deploy/monitoring/start-monitoring.sh
```

或：

```bash
docker compose -f compose-monitoring.yml up -d
```

### 3. 打开 Grafana

- URL: http://127.0.0.1:3000
- 账号: `admin` / `admin`
- Dashboard: **ai-pay-account Monitoring**（自动 provisioning）

Prometheus UI: http://127.0.0.1:9090

## 应用侧配置说明

已在以下配置中启用：

- `dubbo-observability-spring-boot-starter` — Dubbo Micrometer 指标
- `dubbo.metrics.enable=true` — 开启 Dubbo 指标采集
- `management.endpoints.web.exposure.include=prometheus` — 暴露 Prometheus 端点
- `management.metrics.enable.jvm/process/system/hikaricp` — JVM 与连接池指标

## Prometheus 抓取目标

默认配置（`deploy/monitoring/prometheus/prometheus.yml`）：

| Job | Target | 说明 |
|-----|--------|------|
| `pay-account-provider` | `host.docker.internal:8088` | Dubbo Provider + 过账服务 |
| `pay-account-gateway` | `host.docker.internal:8080` | HTTP Gateway + Dubbo Consumer |

Linux 若 `host.docker.internal` 不可用，可改为宿主机 IP 或 `172.17.0.1`。

## Dashboard 面板

| 分组 | 内容 |
|------|------|
| Overview | 服务 UP、CPU、Heap、请求速率 |
| JVM | Heap、GC、线程、CPU |
| Dubbo Provider | RPC QPS、P99 延迟、错误、线程池 |
| Dubbo Consumer | Gateway 侧 Dubbo 调用 |
| HTTP / Gateway | HTTP 速率/延迟、限流 |
| Business Posting | 过账吞吐、耗时、幂等、CAS 冲突 |
| Database | HikariCP 连接与耗时 |

## 自定义业务指标

`PostingEngine` 已接入 `PostingMetrics`：

- `account.posting.total` — 过账成功/失败计数（标签 `businessType`, `result`）
- `account.posting.duration` — 过账耗时直方图
- `account.posting.idempotent` — 幂等命中
- `account.balance.concurrent.conflict` — CAS 并发冲突

## 故障排查

1. **Grafana 无数据**：确认 Prometheus Targets 页面中 job 为 UP
2. **Dubbo 指标为空**：需有实际 RPC 流量；检查 `/actuator/prometheus` 是否含 `dubbo_` 前缀指标
3. **Gateway 抓不到**：确认 gateway 已启动且端口 8080 可访问
4. **Docker 抓不到宿主机**：修改 `prometheus.yml` 中的 target 地址
