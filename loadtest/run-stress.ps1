# Stress test (Windows): naikkan beban bertahap. Hasil: results\stress-<n>\ (jtl + laporan HTML).
# Contoh: .\run-stress.ps1 "-Jusername=admin" "-Jpassword=xxxx" "-JprofileHost=18.205.125.141" "-JprofilePort=80" "-Jmbg3Host=52.206.144.46" "-Jmbg3Port=8083"
foreach ($n in 50, 100, 200) {
    $out = "results\stress-$n"
    Remove-Item -Recurse -Force $out -ErrorAction SilentlyContinue
    New-Item -ItemType Directory -Force $out | Out-Null
    jmeter -n -t simbg3-loadtest.jmx "-Jthreads=$n" "-Jrampup=30" "-Jloops=10" "-JthinkTime=50" @args -l "$out\hasil.jtl" -e -o "$out\report"
    Write-Host "== $n user =="
    Import-Csv "$out\hasil.jtl" | Group-Object label | ForEach-Object {
        "{0}: {1} request, {2} gagal" -f $_.Name, $_.Count, @($_.Group | Where-Object { $_.success -eq 'false' }).Count
    }
}
