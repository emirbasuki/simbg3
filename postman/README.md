# Postman: SIMBG MBG3

## Menyiapkan environment

Import `SIMBG-MBG3.postman_collection.json` dan `SIMBG-MBG3.postman_environment.example.json` ke Postman. Pilih environment **SIMBG-MBG3 Local Example**. Ganti `year` ke tahun yang ingin diuji. `baseUrl` default adalah `http://localhost:8080/api`, dan `kitchenId` default `DPR0001` tersedia dari reference-data seeder.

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