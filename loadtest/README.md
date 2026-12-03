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

## Hasil pengujian (3 Des 2026, dari laptop ke server deployment)
Target: simbg3 di 52.206.144.46:8083, login lewat Profile di 18.205.125.141. Metrik diambil dari `hasil.jtl`
(semua sampel, 4 request per iterasi). Semua uji lulus dengan 0 error.

| Uji | Sampel | Throughput (req/s) | Rata-rata (ms) | p95 (ms) | Error % |
|---|---|---|---|---|---|
| Load 20 user | 1.620 | 34,2 | 269 | 271 | 0,00 |
| Stress 50 user | 2.050 | 48,4 | 274 | 275 | 0,00 |
| Stress 100 user | 4.100 | 95,8 | 273 | 277 | 0,00 |
| Stress 200 user | 8.200 | 190,2 | 273 | 281 | 0,00 |

Catatan:
- Throughput naik hampir linear (34 sampai 190 req/s) dengan latensi hampir datar, jadi batas kemampuan simbg3
  belum tercapai sampai 200 user bersamaan.
- Latensi minimum sekitar 250 ms adalah jeda jaringan dari laptop ke AWS, bukan waktu proses server. Endpoint
  simbg3 (beranda, jadwal, sekolah) rata-rata 267 ms. Login Profile lebih lambat (sekitar 610 ms) karena verifikasi
  kata sandi di Profile.
- Untuk mencari titik jenuh, naikkan beban lebih lanjut (mis. 400 user) setelah berkoordinasi dengan tim, karena
  setiap user login sekali ke Profile.
