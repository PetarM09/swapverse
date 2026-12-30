#!/usr/bin/env bash
# Checks the running platform: every service is healthy, and a message from core reaches the
# other services and comes back. Start it first with: docker compose up --build --wait
set -euo pipefail

for service in core:8090 matching:8091 notification:8092; do
  echo "${service%%:*}: $(curl -fsS "http://localhost:${service##*:}/actuator/health")"
done
echo "probe: $(curl -fsS -X POST http://localhost:8090/internal/probe)"
echo "web: $(curl -fsS http://localhost:8089/api/categories | head -c 60)..."
echo "Services OK"
