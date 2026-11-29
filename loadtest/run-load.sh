#!/usr/bin/env bash
# Load test: beban normal (20 user, 20 iterasi). Hasil: results/load/ (jtl + laporan HTML).
# Pakai: ./run-load.sh -Jusername=petugas_sppg -Jpassword=... 
set -euo pipefail
cd "$(dirname "$0")"
OUT=results/load; rm -rf "$OUT"; mkdir -p "$OUT"
jmeter -n -t simbg3-loadtest.jmx -Jthreads=20 -Jrampup=10 -Jloops=20 "$@" -l "$OUT/hasil.jtl" -e -o "$OUT/report"
echo "Laporan: $OUT/report/index.html"
