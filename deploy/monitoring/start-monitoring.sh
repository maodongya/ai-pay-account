#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
cd "$ROOT_DIR"

echo "Starting Prometheus + Grafana..."
docker compose -f compose-monitoring.yml up -d

echo ""
echo "Monitoring stack is up:"
echo "  Grafana:    http://127.0.0.1:3000  (admin / admin)"
echo "  Prometheus: http://127.0.0.1:9090"
echo ""
echo "Ensure applications expose metrics:"
echo "  Provider: http://127.0.0.1:8088/actuator/prometheus"
echo "  Gateway:  http://127.0.0.1:8080/actuator/prometheus"
echo ""
echo "Prometheus scrapes host.docker.internal:8088 and :8080 by default."
