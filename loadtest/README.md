# Load test dan stress test simbg3 (JMeter)

Skenario ada di `simbg3-loadtest.jmx`. Tiap virtual user login sekali ke Profile (`POST /api/auth/login`),
ambil token JWT, lalu ngulang manggil `GET /api/home`, `/api/jadwal`, `/api/sekolah` (pakai header Bearer)
dan `/actuator/health`. Semua respons harus HTTP 200, kalau tidak dihitung error.

## Yang dibutuhkan
- Apache JMeter 5.6 ke atas (`jmeter` harus ada di PATH), Profile dan simbg3 sudah jalan (lokal atau di server).
- Akun yang rolenya boleh buka endpoint di atas, misalnya ADMIN atau PETUGAS_SPPG.

## Cara menjalankan
Lokal (Profile di :8080, simbg3 di :8083):
```
./run-load.sh -Jusername=<user> -Jpassword=<password>
./run-stress.sh -Jusername=<user> -Jpassword=<password>
```
Ke server deployment:
```
./run-load.sh -Jusername=<user> -Jpassword=<password> -JprofileHost=18.205.125.141 -JprofilePort=80 -Jmbg3Host=52.206.144.46 -Jmbg3Port=8083
```
Di Windows pakai `.\run-load.ps1 -Jusername=<user> -Jpassword=<password>`. Kalau parameter ada spasi atau karakter
khusus, kasih tanda kutip, contohnya `"-Jmbg3Host=localhost"`.

Parameter yang bisa diubah: `threads`, `rampup` (detik), `loops`, `thinkTime` (ms), `protocol`,
`profileHost`, `profilePort`, `mbg3Host`, `mbg3Port`.

## Profil uji
| Uji | Pengguna | Ramp-up | Iterasi | Tujuan |
|---|---|---|---|---|
| Load | 20 | 10 detik | 20 | beban normal, lihat latensi dan error |
| Stress | 50, 100, 200, 400 | 30 detik | 10 | cari batas sebelum error mulai naik |

Laporan HTML ada di `results/<uji>/report/index.html`. Sambil jalan, buka Grafana (`../monitoring`)
buat lihat CPU, heap, dan pool koneksi DB.

## Hasil (3 Des 2026, dari laptop ke server deployment)
Target simbg3 di 52.206.144.46:8083, login lewat Profile di 18.205.125.141. Angka diambil dari `hasil.jtl`
(semua sampel, 4 request per iterasi). Semua uji 0 error.

| Uji | Sampel | Throughput (req/s) | Rata-rata (ms) | p95 (ms) | Error % |
|---|---|---|---|---|---|
| Load 20 user | 1.620 | 34,2 | 269 | 271 | 0,00 |
| Stress 50 user | 2.050 | 48,4 | 274 | 275 | 0,00 |
| Stress 100 user | 4.100 | 95,8 | 273 | 277 | 0,00 |
| Stress 200 user | 8.200 | 190,2 | 273 | 281 | 0,00 |

Load test juga sempat dijalankan ke simbg3 yang jalan di laptop (untuk profiling): 6.420 request,
0 error, rata-rata 10,6 ms, p95 16 ms, sekitar 81 req/s. Bedanya jauh dengan tabel di atas karena
tidak ada jeda jaringan ke AWS.

Laporan JMeter ke server deployment (load 20 user):

![Laporan JMeter ke server](../docs/screenshots/jmeter-load-20-user-server.png)

Laporan JMeter ke simbg3 di laptop (saat profiling):

![Laporan JMeter lokal](../docs/screenshots/jmeter-load-20-user-lokal.png)

Catatan:
- Throughput naik hampir lurus dari 34 sampai 190 req/s sementara latensinya hampir sama, jadi batas simbg3
  belum ketemu sampai 200 user bersamaan.
- Latensi minimum sekitar 250 ms itu jeda jaringan laptop ke AWS, bukan waktu proses server. Endpoint
  simbg3 (beranda, jadwal, sekolah) rata-rata 267 ms. Login Profile lebih lama (sekitar 610 ms) karena
  ada verifikasi password.
- Buat cari titik jenuh, bebannya bisa dinaikin lagi (misalnya 400 user), tapi kabarin tim dulu karena tiap
  user login ke Profile dan itu ikut kena bebannya.
