# Screenshot bukti pengujian

Pastikan tidak ada token, password, atau secret yang kelihatan di gambar.

| Berkas | Isi | Sumber |
|---|---|---|
| `jacoco-coverage.png` | Laporan coverage JaCoCo (gate 95% di baris) | `build/reports/jacoco/test/html/index.html` |
| `gradle-test-security.png` | Hasil `AccessControlMatrixTest` (401/403 per role), 12 tes lulus | `build/reports/tests/test/index.html` |
| `jmeter-load-20-user-server.png` | Load test 20 user ke server deployment, 0 error | `loadtest/results/load/report/index.html` |
| `jmeter-load-20-user-lokal.png` | Load test 20 user ke simbg3 di laptop (saat profiling), 0 error | `loadtest/results/load/report/index.html` |
| `grafana-simbg3-request-latensi.png` | Dashboard SIMBG 3 di Grafana kelompok: status scrape, request per detik, latensi, CPU | Grafana kelompok |
| `grafana-simbg3-jvm-database.png` | Bagian bawah dashboard yang sama: heap, thread, jeda GC, pool koneksi DB | Grafana kelompok |
| `zap-sebelum.png` | Laporan ZAP baseline sebelum ada header keamanan (2 Low) | `securitytest/report/zap-report.html` |
| `zap-sesudah.png` | Laporan ZAP baseline sesudah deploy (0 Low) | `securitytest/report/zap-report.html` |

Yang belum ada: `jfr-hot-methods.png` (hasil `jfr view hot-methods`).

File `.jfr`, `hasil.jtl`, dan laporan HTML mentah jangan ikut di-commit.
