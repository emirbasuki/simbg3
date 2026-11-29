#!/usr/bin/env bash
# OWASP ZAP baseline scan (pasif) terhadap simbg3. Butuh Docker.
# Pakai: ./run-zap-baseline.sh [http://host.docker.internal:8083]
set -euo pipefail
TARGET="${1:-http://host.docker.internal:8083}"
cd "$(dirname "$0")"
mkdir -p report && chmod 777 report
docker run --rm --add-host=host.docker.internal:host-gateway -v "$(pwd)/report:/zap/wrk:rw" \
  ghcr.io/zaproxy/zaproxy:stable zap-baseline.py -t "$TARGET" -r zap-report.html -J zap-report.json -I
echo "Laporan: securitytest/report/zap-report.html"
