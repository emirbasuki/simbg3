# Security testing simbg3

Pengujian dijalankan terhadap server deployment (52.206.144.46:8083) pada 3 Des 2026.

## 1. Matriks akses otomatis
`AccessControlMatrixTest` (JUnit + MockMvc, rantai interceptor JWT dan role yang sama dengan runtime): 12 tes lulus.
Mencakup 401 untuk token tidak ada, rusak, kedaluwarsa, atau tanda tangan diubah, dan 403 untuk role yang salah
(termasuk AHLI_GIZI dan OPERATOR_SEKOLAH pada endpoint yang bukan haknya).

## 2. Uji manual ke server
| Uji | Hasil yang diharapkan | Hasil |
|---|---|---|
| `GET /api/jadwal` tanpa token | 401 | 401 |
| `GET /api/jadwal` token palsu | 401 | 401 |
| `GET /api/internal/dapur` tanpa `X-API-KEY` | 401 | 401 |
| `GET /actuator/env` | 404 (tidak terekspos) | 404 |
| `GET /api/jadwal` token ADMIN | 200 | 200 |
| `GET /api/jadwal` token OPERATOR_SEKOLAH (role tidak berhak) | 403 | 403 |

## 3. OWASP ZAP baseline (pasif)
Ringkasan: 0 High, 0 Medium, 2 Low, 1 Informational, 65 aturan lulus.

| Temuan | Risiko | Tanggapan |
|---|---|---|
| X-Content-Type-Options Header Missing | Low | Diperbaiki: `SecurityHeadersFilter` menambah `nosniff` |
| Cross-Origin-Resource-Policy Header Missing | Low | Diperbaiki: header `same-origin` ditambahkan |
| Storable and Cacheable Content | Informational | Diperbaiki: `Cache-Control: no-store` pada semua respons |

Catatan: pemindaian pasif pada API berbasis token hanya menjangkau sedikit URL (root, robots.txt, sitemap.xml),
sehingga cakupannya melengkapi, bukan menggantikan, matriks akses otomatis di atas.
