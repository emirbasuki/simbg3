# SIMBG MBG3 Backend

REST API untuk modul distribusi porsi SIMBG. Backend menggunakan Spring Boot, PostgreSQL, dan pemisahan controller, service, repository, model, serta DTO.

## Arsitektur

```mermaid
flowchart LR
    subgraph client[Client]
        user[Pengguna]
        browser[Browser desktop / mobile]
        user --> browser
    end

    subgraph frontend[Frontend · Vue 3 SPA · port 5173]
        pages[Halaman aplikasi<br/>Beranda · Sekolah · Jadwal<br/>Pengiriman · Konfirmasi · Statistik]
        app[App.vue<br/>state dan navigasi]
        api[src/services/api.js<br/>REST client]
        pages --> app --> api
    end

    subgraph backend[Backend · Spring Boot · port 8083]
        controller[Controller<br/>HTTP request dan response]
        service[Service<br/>validasi, aturan bisnis,<br/>dan transaksi]
        repository[Repository<br/>Spring Data JPA]
        entity[Model / Entity JPA]
        dto[DTO<br/>kontrak request dan response]
        errors[ApiExceptionHandler<br/>format respons error]
        seeder[ReferenceDataSeeder<br/>data awal Dapur dan Kurir]

        controller --> service --> repository
        repository --> entity
        controller -. request / response .-> dto
        service -. hasil operasi .-> dto
        service -. exception .-> errors
        errors -. error envelope .-> controller
        seeder --> repository
    end

    subgraph database[Database]
        postgres[(PostgreSQL 16<br/>Docker Compose · port 5432)]
        tables[Dapur · Kurir · Sekolah<br/>JadwalDistribusi · Pengiriman<br/>RiwayatStatusPengiriman]
        postgres --- tables
    end

    browser --> pages
    api -->|HTTP / JSON · /api| controller
    repository -->|JPA / JDBC| postgres

    classDef clientNode fill:#f4f4f4,stroke:#c8c8c8,color:#303030
    classDef frontendNode fill:#e8f5f6,stroke:#9ac9ce,color:#245459
    classDef backendNode fill:#fff4df,stroke:#e4bc76,color:#714c1e
    classDef databaseNode fill:#eee8f7,stroke:#b5a4d2,color:#493671
    class user,browser clientNode
    class pages,app,api frontendNode
    class controller,service,repository,entity,dto,errors,seeder backendNode
    class postgres,tables databaseNode
```

Pada mode pengembangan, Vite meneruskan request `/api` ke backend di port `8083`. Controller menerjemahkan HTTP ke kontrak DTO, lalu meneruskan pekerjaan ke service. Aturan bisnis dan transaksi berada di service; repository mengakses persistence melalui JPA. `ApiExceptionHandler` membungkus exception menjadi response API yang konsisten. `ReferenceDataSeeder` mengisi data awal Dapur dan Kurir melalui repository.

Aplikasi ini tetap satu aplikasi monolitik sesuai brief tugas. Diagram menunjukkan batas tanggung jawab layer di dalam aplikasi, bukan service jaringan terpisah.

## Teknologi

- Java 25, Spring Boot 4.1.1 (Spring Web MVC, Spring Data JPA, Validation, Actuator)
- PostgreSQL untuk runtime lokal dan server, H2 untuk unit test
- Autentikasi JWT HS256 yang divalidasi sendiri (`JwtInterceptor`), tanpa Spring Security. Endpoint internal dijaga `X-API-KEY` (`ApiKeyInterceptor`)
- Micrometer dan Prometheus untuk monitoring, JaCoCo untuk coverage
- Gradle Wrapper, Docker, dan GitLab CI/CD

Backend ini terhubung ke service lain lewat HTTP:

| Service | Dipakai untuk |
| --- | --- |
| Profile | Menerbitkan JWT. MBG3 hanya memvalidasi token secara lokal dengan `JWT_SECRET`, jadi Profile yang mati tidak memengaruhi MBG3 |
| MBG1 | Mengambil menu siklus berstatus DISETUJUI untuk mengisi `menuSiklusId` pada pengiriman |
| MBG2 | Sumber data sekolah (replika), rekap penerima aktif, dan sinkronisasi berkala |
| MBG4 | Diberi tahu saat data dapur berubah lewat `Mbg4Notifier` (opsional, hanya kalau `app.clients.mbg4-base-url` diisi). Kegagalan hanya dicatat di log |

Semua panggilan ke service lain lewat interface client (`Mbg1Client`, `Mbg2Client`) supaya mudah di-mock di unit test. Timeout default 5 detik, dan service yang mati atau timeout diperlakukan sebagai tidak tersedia.

## Konfigurasi environment

Salin `.env.example` menjadi `.env`. File `.env` tidak boleh di-commit.

| Variabel | Default | Keterangan |
| --- | --- | --- |
| `SERVER_PORT` | `8083` | Port HTTP backend |
| `DB_URL` | `jdbc:postgresql://localhost:15432/simbg3_db` | JDBC URL PostgreSQL |
| `DB_USERNAME`, `DB_PASSWORD` | `postgres`, `postgres` | Kredensial database |
| `DB_LOCAL_PORT`, `POSTGRES_DB` | `15432`, `simbg3_db` | Dipakai `docker-compose.yml` untuk port host dan nama database |
| `JWT_SECRET` | nilai contoh lokal | Secret HMAC untuk memverifikasi JWT. Harus sama dengan Profile |
| `API_KEY` | nilai contoh lokal | Key untuk header `X-API-KEY` pada `/api/internal/**` dan untuk panggilan ke MBG1 dan MBG2 |
| `MBG1_BASE_URL`, `MBG2_BASE_URL` | `http://localhost:8081`, `http://localhost:8082` | Alamat service lain |
| `MASTER_SYNC_INTERVAL_MENIT` | `5` | Interval sinkronisasi sekolah dari MBG2 |
| `CLIENT_TIMEOUT_SECONDS` | `5` | Timeout koneksi dan baca ke MBG1 dan MBG2 |
| `CORS_ALLOWED_ORIGIN_PATTERNS` | `http://localhost:5173` | Origin frontend yang diizinkan |

Ganti `JWT_SECRET` dan `API_KEY` dengan nilai bersama kelompok sebelum dipakai di server.

## Menjalankan aplikasi

Prasyarat: JDK 25, Docker dengan Docker Compose, dan Node.js/npm untuk frontend.

Di terminal pertama, dari folder backend:

```powershell
docker compose up -d simbg-db
.\gradlew.bat bootRun
```

Backend aktif di `http://localhost:8083`; PostgreSQL berjalan di `localhost:15432`. Konfigurasi default database ada di `docker-compose.yml` dan `src/main/resources/application.yaml`. Spring membuat/memperbarui schema melalui JPA. Lima data Dapur dan lima data Kurir di-seed saat tabel referensi masih kosong.

### Memakai instance PostgreSQL yang sudah ada

Untuk berbagi server PostgreSQL dengan service lain, gunakan database terpisah bernama `simbg3_db` agar skema antarservice tidak tercampur. Jangan jalankan service `simbg-db` dari Compose repo ini pada mode tersebut.

1. Pastikan instance PostgreSQL berjalan dan port-nya dapat diakses dari host. Buat database `simbg3_db` satu kali pada instance tersebut; lewati jika database sudah ada.
2. Salin `.env.example` menjadi `.env` di folder repo ini. Atur koneksi berikut dengan port, username, dan password instance PostgreSQL yang dipakai:

   ```dotenv
   DB_URL=jdbc:postgresql://localhost:<port>/simbg3_db
   DB_USERNAME=postgres
   DB_PASSWORD=<password PostgreSQL>
   ```

3. Dari repo ini, jalankan backend:

   ```powershell
   .\gradlew.bat bootRun
   ```

Untuk mode database mandiri, gunakan `docker compose up -d simbg-db` dari repo kelompok. Compose kelompok memetakan PostgreSQL container port `5432` ke host port `15432` dan membuat database `simbg3_db`.

Di terminal kedua, dari folder frontend:

```powershell
npm ci
npm run dev
```

Buka `http://localhost:5173`. Vite meneruskan request `/api` ke `http://localhost:8083`. Karena itu, jalankan backend dan database sebelum menggunakan halaman yang memuat data API.

Untuk menghentikan database: `docker compose down`. Data PostgreSQL tersimpan pada volume `simbg-postgres-data`; gunakan `docker compose down -v` hanya jika memang ingin menghapus data lokal.

## CI/CD GitLab dan deployment

Pipeline pada repo ini membangun satu image backend dari `Dockerfile` di root dengan Buildah, mengirimnya ke Docker Hub, lalu pada branch `main` mengganti container `simbg3` di VM melalui SSH. Pipeline praktikum yang membangun `backend/author-app`, `backend/library-app`, dan `frontend` adalah contoh untuk repo praktikum; direktori tersebut memang tidak ada di repo SIMBG3 ini.

Atur variabel berikut pada **Settings → CI/CD → Variables** GitLab:

| Variabel | Kegunaan |
| --- | --- |
| `DOCKERHUB_USERNAME`, `DOCKERHUB_PASSWORD` | Login dan push image `simbg3` ke Docker Hub |
| `SSH_PRIVATE_KEY` (tipe **File**), `SSH_USER`, `SSH_HOST`, `SSH_PORT` | Akses SSH ke VM |
| `DOCKER_NETWORK` | Network Docker pada VM yang menghubungkan backend ke PostgreSQL, MBG1, dan MBG2 |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | Koneksi DB dari container. Default URL CI adalah `jdbc:postgresql://praktikum-apap-db:5432/simbg3_db`, mengikuti nama PostgreSQL dan network di P07. Buat database `simbg3_db` di PostgreSQL VM terlebih dahulu; jika hostname VM berbeda, set CI variable `DB_URL`. Jangan gunakan `localhost` laptop atau `localhost:15432`. |
| `JWT_SECRET`, `API_KEY` | Secret bersama yang sama dengan service terkait |
| `MBG1_BASE_URL`, `MBG2_BASE_URL` | Opsional; default CI memakai `http://<SSH_HOST>:8081` dan `http://<SSH_HOST>:8082`. Isi dengan hostname container internal jika service memakai DNS pada Docker network |
| `ALLOWED_ORIGINS` | Origin frontend yang mengakses backend, misalnya `http://<host-frontend>` |

Deploy dijalankan hanya dari branch `main`. Pastikan VM mengizinkan koneksi masuk ke port `8083`, network dan database sudah tersedia, serta konfigurasi CORS memakai origin frontend yang benar. Jangan simpan secret production ke `.env` yang di-commit.

## Quality Assurance
Ringkasan hasil pengujian. Detail dan cara menjalankannya ada di berkas yang ditautkan.

| Aspek | Hasil | Detail |
|---|---|---|
| TDD dan coverage | Unit test Gradle, gate JaCoCo minimal 95% baris | `docs/quality-assurance.md` |
| Load test (JMeter) | 20 user, 0 error. Di laptop rata-rata 10,6 ms, p95 16 ms, sekitar 81 req/s | `loadtest/README.md` |
| Stress test | 50, 100, dan 200 user ke server deployment, 0 error, throughput naik sampai 190 req/s | `loadtest/README.md` |
| Security testing | Matriks akses 401/403 per role (`AccessControlMatrixTest`), OWASP ZAP baseline (Low 2 jadi 0 setelah header keamanan) | `docs/security-testing.md` |
| Profiling (JFR) | Tidak ada hotspot CPU, jeda GC maksimum 27,6 ms, stack trace `ApiException` dimatikan | `docs/profiling.md` |
| Monitoring | Actuator + Prometheus + dashboard Grafana (`monitoring/`), juga terhubung ke Grafana kelompok | `monitoring/README.md` |

Bukti gambar ada di `docs/screenshots/`:

![Laporan JaCoCo](docs/screenshots/jacoco-coverage.png)
![Hasil tes matriks akses](docs/screenshots/gradle-test-security.png)
![Laporan JMeter, 20 pengguna, server deployment](docs/screenshots/jmeter-load-20-user-server.png)
![Grafana SIMBG 3, request dan latensi](docs/screenshots/grafana-simbg3-request-latensi.png)
![Grafana SIMBG 3, JVM dan database](docs/screenshots/grafana-simbg3-jvm-database.png)
![ZAP sebelum perbaikan](docs/screenshots/zap-sebelum.png)
![ZAP sesudah perbaikan](docs/screenshots/zap-sesudah.png)

## Test dan coverage

Jalankan suite yang sama dengan job `verify` GitLab dari terminal VS Code, pada folder backend:

```powershell
.\gradlew.bat clean coverage
```

Task `coverage` menjalankan semua unit test Gradle, membuat report JaCoCo, mencetak persentase line coverage, dan memverifikasi minimum 95%. Buka `build/reports/jacoco/test/html/index.html` untuk melihat rincian. Tombol **Run Test with Coverage** dari Java Test Runner VS Code memakai runner coverage IDE sendiri; angkanya tidak identik dengan JaCoCo. Untuk angka yang dibandingkan dengan GitLab, jalankan task Gradle di atas.

## Autentikasi dan role

Semua endpoint di bawah `/api` (kecuali `/api/internal/**`) wajib mengirim header `Authorization: Bearer <JWT>`. Token diambil dari Profile dan divalidasi lokal.

| Klaim | Keterangan |
| --- | --- |
| `sub` | ID pengguna. Dipakai sebagai `dilakukanOleh` pada riwayat |
| `nama` | Nama pengguna. Dipakai sebagai `namaPelaku` |
| `role` | `ADMIN`, `KOORDINATOR_BGN`, `KEPALA_SPPG`, `PETUGAS_SPPG`, `AHLI_GIZI`, atau `OPERATOR_SEKOLAH` |
| `dapurId` | Wajib untuk `KEPALA_SPPG` dan `PETUGAS_SPPG`. Tanpa klaim ini token ditolak 403 |
| `sekolahId` | Dipakai `OPERATOR_SEKOLAH`. Kalau tidak ada, `sub` dipakai sebagai identitas operator |
| `exp` | Wajib dan belum lewat |

Cakupan data:

- `ADMIN` dan `KOORDINATOR_BGN` melihat semua dapur dan sekolah.
- `KEPALA_SPPG` dan `PETUGAS_SPPG` hanya melihat data dapurnya sendiri (jadwal, pengiriman, sekolah, riwayat, laporan).
- `OPERATOR_SEKOLAH` hanya melihat sekolah dan pengiriman miliknya.
- `AHLI_GIZI` tidak punya akses ke endpoint MBG3 (selalu 403).

Endpoint `/api/internal/**` tidak memakai JWT. Request wajib membawa header `X-API-KEY` yang sama dengan `API_KEY`. Kalau header tidak ada atau salah, responsnya 401 dengan pesan `Unauthorized`.

## Kontrak respons

Respons sukses dan error memakai envelope yang sama. Field `status` di body sama dengan HTTP status.

```json
{
  "status": 200,
  "message": "Success",
  "timestamp": "2026-10-23T12:00:00+07:00",
  "data": []
}
```

| HTTP | Makna |
| --- | --- |
| 200 | Baca atau mutasi berhasil |
| 201 | Resource baru dibuat |
| 400 | Payload, parameter, atau aturan input tidak valid. Parameter wajib yang hilang dibalas `Parameter wajib tidak ditemukan: <nama>` |
| 401 | JWT tidak ada, tidak valid, atau kedaluwarsa. Pada `/api/internal/**`, `X-API-KEY` salah atau tidak ada |
| 403 | Role tidak boleh mengakses, data di luar cakupan dapur atau sekolah, atau token tanpa `dapurId` |
| 404 | ID atau resource tidak ditemukan |
| 405 | Method tidak didukung, misalnya `PUT` atau `DELETE` pada audit trail |
| 409 | Konflik dengan status bisnis, misalnya jadwal bukan Draf, sinkronisasi sedang berjalan, atau data ganda |
| 500 | Kegagalan tak terduga. Detail dicatat di log server |
| 503 | MBG2 tidak dapat dihubungi pada sinkronisasi manual atau rekap penerima |

## Endpoint API

Semua path memakai prefix `/api`. Kolom role memakai singkatan: A = ADMIN, K = KOORDINATOR_BGN, KS = KEPALA_SPPG, P = PETUGAS_SPPG, O = OPERATOR_SEKOLAH.

| Method | Path | Role | Fungsi |
| --- | --- | --- | --- |
| GET | `/home` | A, K, KS, P, O | Ringkasan beranda sesuai role |
| GET | `/dapur`, `/dapur/{id}` | A, K, KS, P | Daftar dan detail dapur |
| POST | `/dapur/create` | A | Tambah dapur (201) |
| PUT | `/dapur/update` | A | Ubah dapur, ID di body |
| DELETE | `/dapur/{id}/nonaktifkan` | A | Nonaktifkan dapur |
| GET | `/kurir` | A, K, KS, P | Daftar kurir |
| GET | `/sekolah` | A, K, KS, P, O | Daftar sekolah (replika MBG2). Filter `status`, `jenjang`, `dapurId`, `penugasan`, `q` |
| GET | `/sekolah/{id}` | A, K, KS, P, O | Detail sekolah dan riwayat pengiriman |
| PUT | `/sekolah/update` | A, K, KS | Atur dapur, kebutuhan porsi, dan kontak sekolah |
| POST | `/sekolah/sinkron` | A | Sinkronisasi sekolah dari MBG2 secara manual |
| GET | `/sekolah/{id}/rekap-penerima` | A, K, KS, P | Rekap penerima aktif dari MBG2 |
| GET | `/jadwal` | A, K, KS, P | Daftar jadwal. Filter `status`, `dapurId`, `dari`, `sampai`, `q` |
| GET | `/jadwal/{id}` | A, K, KS, P | Detail jadwal dan alokasinya |
| POST | `/jadwal/create` | P | Buat jadwal (201) |
| PUT | `/jadwal/update` | P | Ubah total porsi jadwal Draf |
| PUT | `/jadwal/{id}/finalisasi` | KS | Finalisasi jadwal |
| PUT | `/jadwal/batalkan` | KS | Batalkan jadwal, ID dan alasan di body |
| POST | `/jadwal/{id}/salin` | P | Salin jadwal ke tanggal baru (201) |
| POST | `/jadwal/{id}/generate-alokasi` | P | Generate alokasi otomatis |
| GET | `/jadwal/{id}/berita-acara` | A, K, KS | Berita acara, hanya untuk jadwal Selesai |
| GET | `/pengiriman` | A, K, KS, P, O | Daftar pengiriman. Filter `status`, `dapurId`, `q` |
| GET | `/pengiriman/{id}` | A, K, KS, P, O | Detail pengiriman dan timeline riwayat |
| GET | `/pengiriman/antrian-konfirmasi` | A, K, KS, P | Pengiriman Dalam Perjalanan |
| POST | `/pengiriman/create` | P | Tambah alokasi (201) |
| PUT | `/pengiriman/update` | P | Ubah jumlah alokasi |
| DELETE | `/pengiriman/{id}/batalkan` | P | Batalkan alokasi |
| PUT | `/pengiriman/berangkat` | P | Berangkatkan pengiriman |
| PUT | `/pengiriman/gagal` | P | Tandai pengiriman gagal |
| GET | `/pengiriman/statistik?period=BULANAN&year=2026` | A, K, KS | Statistik bulanan atau kuartalan |
| POST | `/konfirmasi/cek` | O | Cek ID pengiriman dan kode konfirmasi |
| PUT | `/konfirmasi` | O | Catat penerimaan sekolah |
| GET | `/laporan/realisasi?dari=&sampai=` | A, K, KS | Laporan realisasi porsi per sekolah. Opsional `dapurId`, `sekolahId` |
| GET | `/riwayat` | A, K, KS | Audit trail status pengiriman. Filter `pengirimanId`, `statusBaru`, `dilakukanOleh` (atau `diubahOleh`), `sumber`, `dari`, `sampai`, `page`, `size` |

Endpoint internal untuk service lain (header `X-API-KEY`, bukan JWT):

| Method | Path | Fungsi |
| --- | --- | --- |
| GET | `/internal/dapur` | Semua dapur. Opsional `updatedSince` |
| GET | `/internal/dapur/{id}` | Detail satu dapur |
| GET | `/internal/pemetaan-sekolah` | Pemetaan sekolah ke dapur. Opsional `dapurId`, `sekolahId` |
| GET | `/internal/pengiriman?sekolahId=` | Pengiriman milik satu sekolah. `sekolahId` wajib |
| GET | `/internal/pengiriman/{id}` | Detail satu pengiriman |
| GET | `/internal/sekolah/{sekolahId}/pengiriman-aktif` | Jumlah pengiriman aktif sebuah sekolah |
| GET | `/internal/realisasi-porsi` | Realisasi porsi, dikelompokkan lewat `groupBy` |
| POST | `/internal/sync/sekolah` | Terima satu data sekolah dari MBG2 |

Health check dan metrik ada di `/actuator/health` dan `/actuator/prometheus` (di luar prefix `/api`).

Contoh payload:

```json
// POST /api/jadwal/create
{ "dapurId": "DPR0001", "tanggalDistribusi": "2026-10-24", "totalPorsiTersedia": 500 }

// POST /api/pengiriman/create
{ "jadwalId": "JDL0001", "sekolahId": "SKL0001", "jumlahPorsiDikirim": 120 }

// PUT /api/pengiriman/berangkat
{ "id": "PGR0001", "kurirId": "KR0001", "waktuBerangkat": "2026-10-24T07:00:00+07:00" }

// PUT /api/konfirmasi
{
  "id": "PGR0001", "kodeKonfirmasi": "AB12CD",
  "waktuDiterima": "2026-10-24T08:30:00+07:00",
  "jenisKonfirmasi": "TERIMA", "jumlahPorsiDiterima": 120,
  "kondisiPenerimaan": "BAIK", "namaPenerimaSekolah": "Bu Sari"
}
```

Untuk skenario request berurutan dan payload lengkap, import `postman/SIMBG-MBG3.postman_collection.json` ke Postman. Gunakan environment lokal yang tidak di-commit untuk base URL dan token.

## Aturan domain yang dijaga

- Sekolah berasal dari MBG2 dan hanya ditulis lewat sinkronisasi. Sinkronisasi berjalan saat start, berkala, dan manual lewat `POST /sekolah/sinkron`. Sinkronisasi manual yang bertabrakan dibalas 409, dan kalau MBG2 mati dibalas 503. Pada sinkronisasi berkala, kegagalan hanya dicatat di log dan replika terakhir tetap dipakai.
- Sekolah yang menjadi NONAKTIF membatalkan otomatis pengiriman Dijadwalkan pada jadwal Draf (pelaku SISTEM). Pengiriman di jadwal Final atau yang sudah berangkat tidak diubah dan ditandai `sekolahNonaktif`.
- Kebutuhan porsi sekolah harus lebih dari 0 dan tidak melebihi kapasitas dapur. Dapur sekolah tidak bisa diganti selama masih ada pengiriman Dijadwalkan atau Dalam Perjalanan.
- Jadwal distribusi tidak boleh di masa lalu, tidak melebihi kapasitas dapur, dan unik per dapur dan tanggal selama belum dibatalkan.
- Jadwal Draf wajib mengalokasikan semua sekolah aktif milik dapur sebelum finalisasi.
- Jumlah alokasi tidak boleh di bawah snapshot kebutuhan sekolah atau melebihi porsi jadwal.
- `menuSiklusId` diisi dari menu DISETUJUI di MBG1 (ID terkecil kalau ada beberapa). Kalau tidak ada menu atau MBG1 tidak tersedia, alokasi tetap tersimpan dengan `menuSiklusId` null. Satu-satunya pemeriksaan menu adalah saat membuat jadwal: harus ada minimal satu menu DISETUJUI untuk dapur dan tanggal tersebut.
- Salin jadwal bersifat atomik. Sekolah yang dilewati (NONAKTIF, pindah dapur, belum punya kebutuhan) dilaporkan pada `data.dilewati`.
- Perubahan status pengiriman menulis satu baris riwayat dengan `dilakukanOleh` dan `namaPelaku` dari token. Riwayat append-only, jadi tidak bisa diubah atau dihapus.
- Pengiriman hanya berangkat pada jadwal Final dan tanggal distribusi yang sama.
- Konfirmasi hanya oleh operator sekolah tujuan. ID tidak ditemukan, kode salah, dan pengiriman sekolah lain dibalas 400 dengan pesan yang sama. Kode dinormalkan ke huruf kapital, dan ADMIN tidak bisa mengonfirmasi.
- Penerimaan setelah batas 240 menit menjadi Kedaluwarsa dengan porsi diterima nol. Tepat 240 menit masih diterima.
- Jadwal selesai otomatis ketika seluruh pengiriman yang tidak dibatalkan mencapai status akhir.
- Laporan realisasi menolak `dari` setelah `sampai` (400).
- NPSN sekolah dan plat nomor kurir unik, NPSN harus delapan digit.

## Struktur kode

```text
src/main/java/id/ac/ui/cs/apap/simbg3/
  api/          ApiException dan helper envelope
  client/       interface dan implementasi client ke MBG1, MBG2, MBG4
  config/       web, CORS, security header filter, dan seeder data referensi
  controller/   endpoint REST
  dto/          payload dan response API
  exception/    pemetaan exception menjadi envelope error
  model/        entity dan enum JPA
  repository/   query persistence
  security/     JWT, role, cakupan data (DataScope), dan API key
  service/      aturan bisnis dan transaksi
src/test/       unit test per lapisan (JUnit, Mockito)
loadtest/       rencana dan skrip JMeter
monitoring/     Prometheus dan Grafana
securitytest/   skrip OWASP ZAP
postman/        koleksi dan environment Postman
docs/           dokumentasi QA, security, profiling, dan screenshot
```

## Catatan perilaku

- Endpoint alokasi hanya satu jalur: `POST /pengiriman/create`, `PUT /pengiriman/update`, dan `DELETE /pengiriman/{id}/batalkan`.
- `GET /sekolah/{id}`: `penerimaAktifTersedia` bernilai boolean (false kalau MBG2 tidak dapat dihubungi, dan `selisihKebutuhan` menjadi null). `peringatan` bernilai true kalau selisih kebutuhan negatif.
- `PUT /sekolah/update` untuk `KEPALA_SPPG` hanya boleh ke dapurnya sendiri. Sekolah yang belum ditugaskan ditugaskan oleh ADMIN atau KOORDINATOR_BGN.
- Sesuai PBI-BE-DIS7, endpoint tambah dan nonaktifkan sekolah tidak ada (404). Sekolah berasal dari MBG2 dan hanya dikonfigurasi lewat `PUT /sekolah/update`.
- Beranda dan statistik bisa berbeda angka karena beranda menghitung hari ini, sedangkan statistik menghitung seluruh periode, termasuk pengiriman bertanggal ke depan.
- Respons selalu membawa header keamanan dasar (`X-Content-Type-Options`, `Cross-Origin-Resource-Policy`, `Cache-Control: no-store`).
