# Platform monitoring simbg3 (Prometheus + Grafana)

simbg3 mengekspos metrik Micrometer di `GET /actuator/prometheus` (juga `/actuator/health`).
Folder ini menjalankan Prometheus dan Grafana dengan dashboard "SIMBG3 - Distribusi Porsi".

## Menjalankan
```
cd monitoring
docker compose up -d
```
- Grafana: http://localhost:3000 (admin / admin), folder SIMBG, dashboard *SIMBG3 - Distribusi Porsi*
- Prometheus: http://localhost:9090/targets (job `simbg3` harus UP)

## Di server deployment
1. Salin folder `monitoring/` ke VM yang sama dengan simbg3.
2. Di `prometheus.yml`, ganti target dengan alamat simbg3 di VM (mis. `52.206.144.46:8083`,
   atau nama kontainer `simbg3:8083` jika Prometheus ikut `simbg-network`).
3. `docker compose up -d`, lalu buka port 3000 di security group VM untuk akses Grafana.
4. Ganti password Grafana lewat variabel `GRAFANA_PASSWORD`.

## Isi dashboard
Status service, request per detik, rasio error 5xx, request per endpoint dan status HTTP,
latensi p95 dan rata-rata, heap JVM, CPU, thread, pool koneksi DB, dan jeda GC.

Catatan keamanan: `/actuator/**` hanya mengekspos `health`, `info`, `prometheus`; batasi akses
port 8083 lewat firewall jika tidak ingin metrik terbuka untuk umum.
