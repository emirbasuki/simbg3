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
Dijalankan dua kali ke server deployment, sebelum dan sesudah `SecurityHeadersFilter` ditambahkan.

| | Sebelum | Sesudah |
|---|---|---|
| High / Medium | 0 / 0 | 0 / 0 |
| Low | 2 | 0 |
| Informational | 1 | 0 |
| Aturan lulus | 65 | 67 |
| Warning tersisa | - | 1 (Non-Storable Content) |

| Temuan awal | Risiko | Tanggapan | Setelah deploy |
|---|---|---|---|
| X-Content-Type-Options Header Missing | Low | `SecurityHeadersFilter` menambahkan `nosniff` | Lulus |
| Cross-Origin-Resource-Policy Header Missing | Low | Ditambahkan header `same-origin` | Hilang dari laporan |
| Storable and Cacheable Content | Informational | Semua respons diberi `Cache-Control: no-store` | Berganti jadi "Non-Storable Content" |

Satu warning yang tersisa, "Non-Storable Content" (pada `/` dan `/sitemap.xml`), hanya pemberitahuan bahwa respons
tidak boleh disimpan cache. Itu memang efek yang kita mau dari `no-store`, jadi bukan kerentanan dan tidak perlu
diperbaiki.

Laporan ZAP sebelum perbaikan:

![Laporan ZAP sebelum](screenshots/zap-sebelum.png)

Laporan ZAP sesudah perbaikan:

![Laporan ZAP sesudah](screenshots/zap-sesudah.png)

Pemindaian pasif ke API yang pakai token cuma menjangkau sedikit URL (root, robots.txt, sitemap.xml),
jadi hasilnya melengkapi matriks akses di atas, bukan menggantikannya.
