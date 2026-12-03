# Security testing simbg3

Pengujian ke server deployment (52.206.144.46:8083) pada 3 Des 2026.

## 1. Matriks akses otomatis
`AccessControlMatrixTest` (JUnit + MockMvc, memakai interceptor JWT dan role yang sama dengan aplikasi asli),
12 tes lulus. Isinya 401 untuk token yang tidak ada, rusak, kedaluwarsa, atau tanda tangannya diubah, dan 403
untuk role yang tidak berhak (termasuk AHLI_GIZI dan OPERATOR_SEKOLAH di endpoint yang bukan haknya).

![Hasil AccessControlMatrixTest](screenshots/gradle-test-security.png)

## 2. Uji manual ke server
| Uji | Yang diharapkan | Hasil |
|---|---|---|
| `GET /api/jadwal` tanpa token | 401 | 401 |
| `GET /api/jadwal` pakai token palsu | 401 | 401 |
| `GET /api/internal/dapur` tanpa `X-API-KEY` | 401 | 401 |
| `GET /actuator/env` | 404 (tidak terbuka) | 404 |
| `GET /api/jadwal` token ADMIN | 200 | 200 |
| `GET /api/jadwal` token OPERATOR_SEKOLAH (role tidak berhak) | 403 | 403 |

## 3. OWASP ZAP baseline (pasif)
Hasil awal: 0 High, 0 Medium, 2 Low, 1 Informational, 65 aturan lulus.

| Temuan | Risiko | Tanggapan |
|---|---|---|
| X-Content-Type-Options Header Missing | Low | `SecurityHeadersFilter` menambahkan `nosniff` |
| Cross-Origin-Resource-Policy Header Missing | Low | Ditambahkan header `same-origin` |
| Storable and Cacheable Content | Informational | Semua respons diberi `Cache-Control: no-store` |

Laporan ZAP sebelum perbaikan:

![Laporan ZAP sebelum](screenshots/zap-sebelum.png)

Perbaikan di tabel ini sudah ada di kode, tapi ZAP perlu dijalankan lagi setelah deploy ulang untuk
memastikan ketiganya hilang dari laporan.

Pemindaian pasif ke API yang pakai token cuma menjangkau sedikit URL (root, robots.txt, sitemap.xml),
jadi hasilnya melengkapi matriks akses di atas, bukan menggantikannya.
