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

## Kontrak respons

Respons sukses dan error menggunakan envelope yang sama. Field `status` di body mengikuti HTTP status.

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
| 400 | Payload, parameter, atau aturan input tidak valid |
| 404 | ID referensi/resource tidak ditemukan |
| 409 | Konflik dengan status bisnis atau constraint data |
| 405 | HTTP method tidak didukung |
| 500 | Kegagalan tak terduga; detail exception dicatat di log server |

## Endpoint API

Semua path memakai prefix `/api`.

| Method | Path | Fungsi |
| --- | --- | --- |
| GET | `/dapur` | Daftar dapur referensi |
| GET | `/kurir` | Daftar kurir referensi |
| GET | `/sekolah` | Daftar sekolah (replika MBG2) |
| GET | `/sekolah/{id}` | Detail sekolah beserta riwayat pengiriman |
| PUT | `/sekolah/update` | Ubah data sekolah; ID dikirim pada body |
| GET, POST | `/jadwal` | Daftar dan buat jadwal (POST: 201) |
| GET, PUT | `/jadwal/{id}` | Detail dan ubah jumlah porsi jadwal Draf |
| POST | `/jadwal/{id}/finalisasi` | Finalisasi jadwal |
| POST | `/jadwal/{id}/batalkan` | Batalkan jadwal dengan alasan |
| POST | `/jadwal/{id}/generate-alokasi` | Generate alokasi otomatis |
| GET | `/pengiriman` | Daftar pengiriman |
| GET | `/pengiriman/{id}` | Detail pengiriman dan timeline riwayat |
| GET | `/pengiriman/antrian-konfirmasi` | Pengiriman Dalam Perjalanan |
| POST | `/pengiriman/create` | Tambah alokasi melalui endpoint frontend (201) |
| PUT | `/pengiriman/update` | Ubah jumlah alokasi melalui endpoint frontend |
| DELETE | `/pengiriman/{id}/batalkan` | Soft delete alokasi |
| PUT | `/pengiriman/berangkat` | Berangkatkan pengiriman |
| PUT | `/pengiriman/gagal` | Tandai pengiriman gagal |
| POST | `/konfirmasi/cek` | Validasi ID dan kode konfirmasi |
| PUT | `/konfirmasi` | Catat penerimaan sekolah |
| GET | `/pengiriman/statistik?period=BULANAN&year=2026` | Statistik bulanan atau kuartalan |

Payload create jadwal:

```json
{
  "dapurId": "DPR0001",
  "tanggalDistribusi": "2026-10-24",
  "totalPorsiTersedia": 500
}
```

Untuk daftar skenario request berurutan dan payload lengkap, import `postman/SIMBG-MBG3.postman_collection.json` ke Postman. Gunakan environment lokal yang tidak di-commit untuk menyimpan base URL dan ID uji.

## Aturan domain yang dijaga

- NPSN sekolah dan plat nomor kurir unik; NPSN harus delapan digit.
- Jadwal distribusi tidak boleh di masa lalu, tidak melebihi kapasitas dapur, dan unik per dapur/tanggal selama belum dibatalkan.
- Jadwal Draf wajib mengalokasikan semua sekolah aktif milik dapur sebelum finalisasi.
- Jumlah alokasi tidak boleh di bawah snapshot kebutuhan sekolah atau melebihi porsi jadwal.
- Perubahan status pengiriman mencatat riwayat; riwayat bersifat append-only.
- Pengiriman hanya berangkat pada jadwal Final dan tanggal distribusi yang sama.
- Penerimaan setelah batas 240 menit menjadi Kedaluwarsa dengan porsi diterima nol; tepat 240 menit masih diterima.
- Jadwal selesai otomatis ketika seluruh pengiriman yang tidak dibatalkan mencapai status akhir.

## Struktur kode

```text
config/       seeding dan konfigurasi web
controller/   endpoint REST
dto/          payload dan response API
exception/    pemetaan exception menjadi API envelope
model/        entity dan enum JPA
repository/   query persistence
service/      validasi domain, aturan bisnis, transaksi
```

Untuk detail skenario request, gunakan dokumentasi Postman di folder `postman/`.


## Catatan perilaku

- Endpoint alokasi hanya satu jalur: `POST /pengiriman/create`, `PUT /pengiriman/update`, `DELETE /pengiriman/{id}/batalkan`; endpoint duplikat di bawah `/jadwal/{id}/pengiriman` dan `/pengiriman/{id}/draft|berangkat|gagal` dihapus.
- `GET /sekolah/{id}`: `penerimaAktifTersedia` bernilai boolean (false bila MBG2 tidak dapat dihubungi, `selisihKebutuhan` null), `peringatan` true bila selisih kebutuhan negatif.
- KEPALA_SPPG dan PETUGAS_SPPG hanya melihat sekolah di dapurnya (BE-DIS6); sekolah yang belum ditugaskan ditugaskan oleh ADMIN atau KOORDINATOR_BGN.
- JWT KEPALA_SPPG/PETUGAS_SPPG tanpa klaim `dapurId` ditolak 403; OPERATOR_SEKOLAH tanpa klaim `sekolahId` memakai `sub` sebagai identitas.
- Aturan finalisasi DIS21 mengikuti backlog.
- Sesuai PBI-BE-DIS7, endpoint tambah sekolah dan nonaktifkan sekolah tidak ada (404); sekolah berasal dari MBG2 dan hanya dikonfigurasi lewat `PUT /sekolah/update` (dapur, kebutuhan porsi, kontak).
