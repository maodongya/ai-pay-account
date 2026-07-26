#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

SERVER_PORT="${SERVER_PORT:-8088}"
DUBBO_PORT="${DUBBO_PORT:-50051}"
MYSQL_HOST="${MYSQL_HOST:-127.0.0.1}"
MYSQL_PORT="${MYSQL_PORT:-3306}"
REDIS_HOST="${REDIS_HOST:-127.0.0.1}"
REDIS_PORT="${REDIS_PORT:-6379}"
WAIT_TIMEOUT="${WAIT_TIMEOUT:-90}"
MYSQL_CONTAINER="${MYSQL_CONTAINER:-mysql8}"
REDIS_CONTAINER="${REDIS_CONTAINER:-redis7}"

stop_port() {
  local port="$1"
  local name="$2"
  local pids
  pids="$(lsof -ti tcp:"${port}" -sTCP:LISTEN 2>/dev/null || true)"
  if [[ -n "${pids}" ]]; then
    echo "Stopping ${name} on port ${port} (pid: ${pids})..."
    kill ${pids} 2>/dev/null || true
    sleep 2
    pids="$(lsof -ti tcp:"${port}" -sTCP:LISTEN 2>/dev/null || true)"
    if [[ -n "${pids}" ]]; then
      kill -9 ${pids} 2>/dev/null || true
    fi
  fi
}

port_open() {
  nc -z "$1" "$2" >/dev/null 2>&1
}

wait_for_port() {
  local host="$1"
  local port="$2"
  local name="$3"
  local elapsed=0
  while ! port_open "${host}" "${port}"; do
    if (( elapsed >= WAIT_TIMEOUT )); then
      echo ""
      echo "ERROR: ${name} is not reachable at ${host}:${port} after ${WAIT_TIMEOUT}s."
      echo "Please ensure Docker is running and required containers are up, e.g.:"
      echo "  docker start ${MYSQL_CONTAINER} ${REDIS_CONTAINER}"
      exit 1
    fi
    echo "Waiting for ${name} at ${host}:${port}... (${elapsed}s/${WAIT_TIMEOUT}s)"
    sleep 2
    elapsed=$((elapsed + 2))
  done
  echo "${name} is ready at ${host}:${port}"
}

start_existing_container() {
  local name="$1"
  if ! docker info >/dev/null 2>&1; then
    return 1
  fi
  if ! docker ps -a --format '{{.Names}}' | grep -qx "${name}"; then
    return 0
  fi
  if docker ps --format '{{.Names}}' | grep -qx "${name}"; then
    return 0
  fi
  echo "Starting existing container: ${name}"
  docker start "${name}" >/dev/null
}

ensure_dependencies() {
  if docker info >/dev/null 2>&1; then
    start_existing_container "${MYSQL_CONTAINER}" || true
    start_existing_container "${REDIS_CONTAINER}" || true
  elif ! port_open "${MYSQL_HOST}" "${MYSQL_PORT}"; then
    echo "ERROR: Docker daemon is not running and MySQL is unavailable at ${MYSQL_HOST}:${MYSQL_PORT}."
    echo "Start Docker first, then run: docker start ${MYSQL_CONTAINER}"
    exit 1
  fi
  wait_for_port "${MYSQL_HOST}" "${MYSQL_PORT}" "MySQL"
}

stop_port "${SERVER_PORT}" "HTTP"
stop_port "${DUBBO_PORT}" "Dubbo"
ensure_dependencies

export ACCOUNT_DB_PASSWORD="${ACCOUNT_DB_PASSWORD:-pay_account}"
export ACCOUNT_DB_USERNAME="${ACCOUNT_DB_USERNAME:-pay_account}"
export ACCOUNT_DB_URL="${ACCOUNT_DB_URL:-jdbc:mysql://${MYSQL_HOST}:${MYSQL_PORT}/pay_account?useUnicode=true&characterEncoding=utf8&serverTimezone=UTC&allowPublicKeyRetrieval=true&useSSL=false}"
export REDIS_HOST
export REDIS_PORT
export DUBBO_HOST="${DUBBO_HOST:-127.0.0.1}"
export SERVER_PORT
export DUBBO_PORT

SPRING_PROFILES="${SPRING_PROFILES:-mysql}"
if [[ "${PAY_ACCOUNT_MQ_ENABLED:-false}" == "true" ]]; then
  SPRING_PROFILES="${SPRING_PROFILES},mq"
fi

echo "Starting pay-account-app (profile=${SPRING_PROFILES}, port=${SERVER_PORT})..."
exec mvn -pl pay-account-app -am spring-boot:run -Dspring-boot.run.profiles="${SPRING_PROFILES}"
