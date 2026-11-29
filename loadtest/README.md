# Load test dan stress test simbg3 (Apache JMeter)

Skenario `simbg3-loadtest.jmx`: tiap virtual user login sekali ke Profile (`POST /api/auth/login`),
mengambil token JWT, lalu berulang memanggil `GET /api/home`, `/api/jadwal`, `/api/sekolah`
(dengan header Bearer) dan `/actuator/health`. Setiap respons harus HTTP 200.

## Prasyarat
- Apache JMeter 5.6+ (`jmeter` ada di PATH), Profile dan simbg3 berjalan (lokal atau server).
- Akun dengan role yang boleh membuka endpoint di atas (mis. PETUGAS_SPPG atau ADMIN).

## Menjalankan
Lokal (Profile :8080, simbg3 :8083):
```
./run-load.sh -Jusername=<user> -Jpassword=<password>
./run-stress.sh -Jusername=<user> -Jpassword=<password>
```
Server deployment:
```
./run-load.sh -Jusername=<user> -Jpassword=<password> -JprofileHost=18.205.125.141 -JprofilePort=8080 -Jmbg3Host=52.206.144.46 -Jmbg3Port=8083
```
Windows: `.\run-load.ps1 -Jusername=<user> -Jpassword=<password>`.

Parameter: `threads`, `rampup` (detik), `loops`, `thinkTime` (ms), `protocol`, `profileHost/Port`, `mbg3Host/Port`.

## Profil uji
| Uji | Pengguna | Ramp-up | Iterasi | Tujuan |
|---|---|---|---|---|
| Load | 20 | 10 dtk | 20 | beban normal, cek latensi dan error |
| Stress | 50, 100, 200, 400 | 30 dtk | 10 | cari batas kemampuan sebelum error naik |

Laporan HTML ada di `results/<uji>/report/index.html` (didapat dari `-e -o`). Jalankan Grafana
(`../monitoring`) bersamaan untuk melihat CPU, heap, dan pool DB selama uji.

## Mencatat hasil
Isi tabel ini setelah menjalankan uji dan lampirkan screenshot laporan JMeter dan Grafana.

| Uji | Throughput (req/s) | Rata-rata (ms) | p95 (ms) | Error % | Catatan |
|---|---|---|---|---|---|
| Load 20 user | | | | | |
| Stress 50 user | | | | | |
| Stress 100 user | | | | | |
| Stress 200 user | | | | | |
| Stress 400 user | | | | | |
