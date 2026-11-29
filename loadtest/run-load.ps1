# Load test (Windows). Contoh: .\run-load.ps1 -Jusername=petugas_sppg -Jpassword=xxxx
$out = "results\load"
Remove-Item -Recurse -Force $out -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Force $out | Out-Null
jmeter -n -t simbg3-loadtest.jmx -Jthreads=20 -Jrampup=10 -Jloops=20 @args -l "$out\hasil.jtl" -e -o "$out\report"
Write-Host "Laporan: $out\report\index.html"
