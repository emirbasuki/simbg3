# Postman: SIMBG MBG3

## Menyiapkan environment

Import `SIMBG-MBG3.postman_collection.json` dan `SIMBG-MBG3.postman_environment.example.json` ke Postman. Pilih environment **SIMBG-MBG3 Local Example**. `baseUrl` MBG3 default adalah `http://localhost:8083/api`, dan `kitchenId` default `DPR0001` tersedia dari reference-data seeder.

Jalankan Profile terpisah di `http://localhost:8080`, lalu login melalui `POST http://localhost:8080/api/auth/login`. Profile dan MBG3 harus memakai nilai `JWT_SECRET` yang sama (nilai default lokal pada kedua service sudah disamakan). Salin nilai `data.token` dari response ke variable rahasia `jwtToken` pada environment Postman. Semua request publik pada collection otomatis memakai `Authorization: Bearer {{jwtToken}}`. Gunakan token dengan role yang sesuai untuk skenario tiap kriteria.

File environment pribadi bernama `SIMBG-MBG3.local.postman_environment.json` tidak disertakan agar nilai lokal tidak ikut dipublikasikan. Jika Anda sudah memilikinya, Anda bisa tetap menggunakannya.

## Alur utama

Jalankan folder **0**, **1**, **2**, lalu **3** secara berurutan. Request Detail/Update memerlukan ID yang disimpan oleh test script setelah request create berhasil.

Collection membuat NPSN uji baru sebelum create sekolah. Saat membuat jadwal, collection memilih tanggal distribusi 30–119 hari ke depan dan mengatur `departureAt`, `receivedAt`, serta `expiredAt` sesuai tanggal tersebut. Dapur uji dapat diubah melalui `kitchenId`.

Request create sekolah, jadwal, dan alokasi menyimpan ID dari respons HTTP 201. `Berangkatkan Pengiriman Uji` menyimpan kode konfirmasi untuk langkah cek dan konfirmasi.

## Skenario kondisional

Folder **4. Uji operasi kondisional** memerlukan status tertentu. Request ini dilewati secara default, termasuk saat seluruh collection dijalankan. Untuk mencoba satu skenario, ubah `runConditionalTests` menjadi `true`, pastikan prasyarat status/ID pada deskripsi request terpenuhi, lalu kirim satu request. Kembalikan nilainya ke `false` setelah selesai.

Generate Alokasi Otomatis hanya berjalan pada jadwal Draf. Nonaktifkan sekolah paling akhir karena status Nonaktif bersifat final.

## Statistik dan respons

Endpoint statistik memerlukan `period` bernilai `BULANAN` atau `KUARTAL` serta `year` yang valid. Respons API menggunakan envelope `status`, `message`, `timestamp`, dan `data`. Untuk request gagal, periksa HTTP status dan `message` sebelum membaca `data`.

## Cek cepat PBI-BE-DIS1 dan PBI-BE-DIS2

1. Jalankan Postgres dan backend MBG3. Backend default memakai port `8083`; port Profile tetap `8080`.
2. Kirim `GET {{baseUrl}}/dapur` tanpa Authorization: harus `401`, dengan envelope `status`, `message`, `timestamp`, `data`.
3. Ulangi dengan token kosong/rusak atau token yang sudah kedaluwarsa: harus tetap `401`. Dengan token valid dari Profile, endpoint yang diizinkan harus `200`.
4. Periksa payload token secara lokal: harus ada `sub`, `role`, dan `nama`; token Kepala/Petugas juga memuat `dapurId`, sedangkan Operator memuat `sekolahId`. Setelah mendapatkan token valid, hentikan sementara service Profile lalu ulangi `GET {{baseUrl}}/dapur`: harus tetap `200`. Ini membuktikan MBG3 memvalidasi signature JWT lokal dan tidak memanggil Profile untuk setiap request.
5. Dengan role yang tidak diizinkan, panggil endpoint terlarang, misalnya `POST {{baseUrl}}/sekolah/sinkron` menggunakan token Petugas: harus `403`.
6. Bandingkan token Petugas/Kepala dari dua dapur. Baca detail jadwal atau pengiriman milik dapur lain: harus `403`. Untuk uji perubahan tanpa mengubah data, kirim `PUT {{baseUrl}}/jadwal/update` dengan body `{"id":"JDLxxxx","totalPorsiTersedia":1000}`, ganti `JDLxxxx` dengan ID jadwal Dapur B, dan gunakan token Petugas Dapur A: harus `403`. Daftar pengiriman token Petugas hanya memuat dapurnya.
7. Dengan token Operator Sekolah, kirim `GET {{baseUrl}}/pengiriman` tanpa parameter sekolah. Semua `data[*].sekolah.id` harus sama dengan `sekolahId` token. Periksa response list dan `GET /pengiriman/{id}`: properti `kodeKonfirmasi` harus tidak ada. Ulangi pemeriksaan ketiadaan properti tersebut dengan token Koordinator.
8. Panggil `GET {{baseUrl}}/internal/dapur` tanpa header autentikasi dan dengan Bearer JWT saja: keduanya harus `401`. Untuk request tanpa header, set Authorization ke **No Auth** agar Bearer token collection tidak ikut terkirim. Untuk request valid, set Authorization ke **No Auth**, tambahkan header `X-API-KEY: {{apiKey}}`, isi variable `apiKey` dengan nilai yang sama seperti `API_KEY` MBG3: harus `200`.
9. Pada response sukses/error, periksa empat field envelope. Status jadwal/pengiriman, jenjang, kondisi, dan kendaraan harus memakai nilai UPPER_SNAKE; tanggal berupa `yyyy-MM-dd`; tanggal-waktu berakhir `+07:00`. ID dapur/jadwal/pengiriman/riwayat baru harus berawalan DPR/JDL/PGR/RSP; KR disediakan seeder dan SKL berasal dari replika MBG2.
10. Untuk melihat 503, hentikan MBG2 lalu panggil sinkronisasi sekolah memakai token Admin. Harus `503` dan field `message` menyebut MBG2. Hidupkan kembali MBG2 setelah pemeriksaan.

Catatan: prefix `INP` tercantum di kriteria, tetapi source model aktif MBG3 saat ini tidak memiliki entitas yang menggunakan ID tersebut. Saya belum bisa mencentang butir itu sampai entitas/endpoint yang dimaksud ditemukan.
