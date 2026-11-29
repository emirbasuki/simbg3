#!/usr/bin/env bash
# Stress test: naikkan beban bertahap sampai batas (50 -> 100 -> 200 -> 400 user). Hasil: results/stress-<n>/.
set -euo pipefail
cd "$(dirname "$0")"
for N in 50 100 200 400; do
  OUT="results/stress-$N"; rm -rf "$OUT"; mkdir -p "$OUT"
  jmeter -n -t simbg3-loadtest.jmx -Jthreads=$N -Jrampup=30 -Jloops=10 -JthinkTime=50 "$@" -l "$OUT/hasil.jtl" -e -o "$OUT/report"
  echo "Selesai $N user -> $OUT/report/index.html"
done
