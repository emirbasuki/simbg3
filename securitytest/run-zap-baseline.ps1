# OWASP ZAP baseline scan (Windows PowerShell). Butuh Docker Desktop.
param([string]$Target = "http://host.docker.internal:8083")
$report = Join-Path $PSScriptRoot "report"
New-Item -ItemType Directory -Force $report | Out-Null
docker run --rm -v "${report}:/zap/wrk:rw" ghcr.io/zaproxy/zaproxy:stable zap-baseline.py -t $Target -r zap-report.html -J zap-report.json -I
Write-Host "Laporan: securitytest\report\zap-report.html"
