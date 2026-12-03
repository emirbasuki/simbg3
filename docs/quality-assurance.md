# Quality Assurance simbg3

Pemetaan bukti ke rubrik Quality Assurance Tugas Kelompok.

| Kriteria rubrik | Bukti di repositori | Cara menunjukkan |
|---|---|---|
| TDD dengan coverage minimal 80% | Unit test di `src/test`, gate JaCoCo 95% di `build.gradle` | Jalankan `./gradlew test jacocoTestReport jacocoTestCoverageVerification`, laporannya di `build/reports/jacoco`. Riwayat commit menunjukkan tes ditulis bareng kodenya |
| Load testing | `loadtest/` (JMeter) | Jalankan `run-load`, buka laporan HTML dan tabel hasil di `loadtest/README.md` |
| Stress testing | `loadtest/run-stress` (50 sampai 400 user) | Tunjukkan hasil per tingkat beban dan kapan error mulai naik |
| Security testing | `AccessControlMatrixTest` (401/403 per role) dan `securitytest/` (OWASP ZAP baseline) | Jalankan `./gradlew test`, lalu `securitytest/run-zap-baseline` dan buka laporannya |
| Profiling | `docs/profiling.md` (JFR) | Tunjukkan temuan di dokumen itu, dan file `.jfr` kalau perlu di JDK Mission Control |
| Monitoring di server | `monitoring/` (Prometheus + Grafana) dan `/actuator/prometheus` | Buka dashboard Grafana saat load test jalan |

Screenshot buktinya ada di `docs/screenshots/`.

Coverage JaCoCo:

![Laporan JaCoCo](screenshots/jacoco-coverage.png)

## Urutan demo
1. Jalankan `./gradlew test jacocoTestReport`, tunjukkan coverage.
2. Nyalakan `monitoring/`, cek target `simbg3` statusnya UP.
3. Jalankan load test, tunjukkan dashboard Grafana ikut bergerak dan laporan JMeter.
4. Tunjukkan hasil ZAP dan tes matriks akses 401/403.
5. Tunjukkan satu temuan profiling beserta perbaikannya.

## Catatan
Semua angka di `loadtest/README.md` dan `docs/profiling.md` berasal dari hasil uji yang benar-benar
dijalankan, bukan perkiraan. Kalau diulang, angkanya bisa sedikit berbeda.
