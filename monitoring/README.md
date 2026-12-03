# Monitoring simbg3 (Prometheus + Grafana)

simbg3 mengeluarkan metrik Micrometer di `GET /actuator/prometheus` (ada juga `/actuator/health`).
Folder ini isinya Prometheus dan Grafana dengan dashboard "SIMBG3 - Distribusi Porsi".

## Menjalankan
```
cd monitoring
docker compose up -d
```
- Grafana di http://localhost:3000 (login admin / admin), dashboard ada di folder SIMBG.
- Prometheus di http://localhost:9090/targets, job `simbg3` harus berstatus UP.

## Di server deployment
1. Salin folder `monitoring/` ke VM yang sama dengan simbg3.
2. Di `prometheus.yml`, ganti target ke alamat simbg3 di VM. Bisa `host.docker.internal:8083`, atau
   `simbg3:8083` kalau Prometheus satu network dengan kontainer simbg3.
3. Jalankan `docker compose up -d`, lalu buka port 3000 di security group VM supaya Grafana bisa diakses.
4. Ganti password Grafana lewat variabel `GRAFANA_PASSWORD`.

## Isi dashboard
Status service, request per detik, persentase error 5xx, request per endpoint dan status HTTP,
latensi p95 dan rata-rata, heap JVM, CPU, thread, pool koneksi DB, dan jeda GC.

Dashboard SIMBG 3 di Grafana kelompok saat load test berjalan (status scrape, request per detik, latensi p50 dan p95, CPU):

![Grafana SIMBG 3, request dan latensi](../docs/screenshots/grafana-simbg3-request-latensi.png)

Bagian bawah dashboard yang sama (heap, thread, jeda GC, pool koneksi database):

![Grafana SIMBG 3, JVM dan database](../docs/screenshots/grafana-simbg3-jvm-database.png)

Panel "Error HTTP per detik" kosong karena tidak ada respons 5xx selama pengujian.

Catatan: `/actuator/**` cuma membuka `health` dan `prometheus`. Kalau metrik tidak mau
terbuka buat umum, batasi akses port 8083 lewat firewall.
