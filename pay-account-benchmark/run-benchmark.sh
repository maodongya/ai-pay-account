#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
TPS="${BENCHMARK_TARGET_TPS:-30}"
DURATION="${BENCHMARK_DURATION_SECONDS:-300}"
DB_PASSWORD="${ACCOUNT_DB_PASSWORD:-pay_account}"
MODE="${BENCHMARK_MODE:-in-app}"

build() {
  mvn -pl pay-account-app,pay-account-benchmark -am -DskipTests package -q
}

run_in_app() {
  echo "Running in-app Dubbo benchmark: ${TPS} TPS for ${DURATION}s (injvm, same JVM as provider)"
  ACCOUNT_DB_PASSWORD="$DB_PASSWORD" \
    SPRING_PROFILES_ACTIVE=mysql,benchmark \
    BENCHMARK_TARGET_TPS="$TPS" \
    BENCHMARK_DURATION_SECONDS="$DURATION" \
    java -jar "$ROOT/pay-account-app/target/pay-account-app-1.0.0-SNAPSHOT.jar"
}

run_standalone() {
  echo "Starting provider..."
  pkill -f "pay-account-app-1.0.0-SNAPSHOT.jar" 2>/dev/null || true
  ACCOUNT_DB_PASSWORD="$DB_PASSWORD" \
    SPRING_PROFILES_ACTIVE=mysql \
    DUBBO_HOST=127.0.0.1 \
    java -jar "$ROOT/pay-account-app/target/pay-account-app-1.0.0-SNAPSHOT.jar" >/tmp/pay-account-provider.log 2>&1 &
  PROVIDER_PID=$!
  trap 'kill "$PROVIDER_PID" 2>/dev/null || true' EXIT
  for _ in $(seq 1 60); do
    if curl -sf "http://127.0.0.1:8088/actuator/health" >/dev/null 2>&1; then
      break
    fi
    sleep 1
  done
  echo "Running standalone Dubbo consumer benchmark: ${TPS} TPS for ${DURATION}s"
  BENCHMARK_PROVIDER_URL="${BENCHMARK_PROVIDER_URL:-dubbo://127.0.0.1:50051}" \
    BENCHMARK_TARGET_TPS="$TPS" \
    BENCHMARK_DURATION_SECONDS="$DURATION" \
    java -jar "$ROOT/pay-account-benchmark/target/pay-account-benchmark-1.0.0-SNAPSHOT.jar"
}

build
case "$MODE" in
  in-app) run_in_app ;;
  standalone) run_standalone ;;
  *) echo "Unknown BENCHMARK_MODE=$MODE (use in-app or standalone)" >&2; exit 1 ;;
esac
