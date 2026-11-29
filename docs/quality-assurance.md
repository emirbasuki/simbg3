# Quality Assurance simbg3

Pemetaan terhadap rubrik "Quality Assurance" Tugas Kelompok.

| Kriteria rubrik | Bukti di repositori | Cara menunjukkan |
|---|---|---|
| TDD dengan coverage >= 80% | Unit test di `src/test`; gate JaCoCo 95% di `build.gradle` | `./gradlew test jacocoTestReport jacocoTestCoverageVerification`; laporan di `build/reports/jacoco`; riwayat commit menunjukkan test ditulis bersama atau sebelum kode |
| Load testing | `loadtest/` (JMeter, `run-load.sh`) | Jalankan skrip, tampilkan laporan HTML dan tabel hasil di `loadtest/README.md` |
| Stress testing | `loadtest/run-stress.sh` (50 sampai 400 user) | Tampilkan batas beban dan titik error mulai naik |
| Security testing | `AccessControlMatrixTest` (401/403 per role), `securitytest/` (OWASP ZAP baseline) | `./gradlew test`; jalankan `securitytest/run-zap-baseline.sh`, tampilkan laporan |
| Profiling | `docs/profiling.md` (JFR) | Tampilkan file `.jfr` di JDK Mission Control dan temuan yang dicatat |
| Platform monitoring di server | `monitoring/` (Prometheus + Grafana) + `/actuator/prometheus` | Buka dashboard Grafana di server selama load test |

## Urutan demo QA (ringkas)
1. `./gradlew test jacocoTestReport` lalu tunjukkan coverage.
2. Nyalakan `monitoring/` dan tunjukkan target `simbg3` berstatus UP.
3. Jalankan `loadtest/run-load.sh`, tunjukkan dashboard Grafana bergerak dan laporan JMeter.
4. Tunjukkan hasil ZAP dan test matriks akses 401/403.
5. Tunjukkan satu temuan profiling dan perbaikannya.

## Catatan jujur
Tabel hasil di `loadtest/README.md` dan `docs/profiling.md` baru terisi setelah uji dijalankan
pada environment Anda; angka jangan dikarang.
