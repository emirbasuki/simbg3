# Profiling simbg3 (Java Flight Recorder)

Profiling pakai JFR yang sudah bawaan JDK 25, jadi tidak perlu library tambahan.

## 1. Rekam saat ada beban
Build jar dulu (`./gradlew bootJar`), lalu jalankan simbg3 di laptop dengan perekaman:
```
java "-XX:StartFlightRecording=filename=simbg3.jfr,settings=profile,dumponexit=true" -jar build/libs/simbg3-0.0.1-SNAPSHOT.jar
```
Env `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`, dan `API_KEY` harus sudah diisi di terminal yang sama.
Kalau DB lokal jalan di Docker, pakai `127.0.0.1` di `DB_URL` supaya tidak nyasar ke proses lain di port yang sama.

Sambil jalan, nyalakan load test dari terminal lain (`loadtest/run-load`, arahkan ke `localhost:8083`). Setelah
selesai, hentikan aplikasi dengan Ctrl+C. Karena ada `dumponexit=true`, file `simbg3.jfr` langsung tertulis.

## 2. Analisis
Bisa dibuka di JDK Mission Control, atau pakai CLI:
```
jfr summary simbg3.jfr
jfr view hot-methods simbg3.jfr
jfr view allocation-by-site simbg3.jfr
jfr view exception-by-type simbg3.jfr
jfr view exception-by-site simbg3.jfr
jfr view gc-pauses simbg3.jfr
```

## 3. Hasil
Rekaman dari simbg3 di laptop (Java 25, Postgres 16 lokal) dengan beban JMeter 20 user: 6.420 request, 0 error,
rata-rata 10,6 ms, p95 16 ms, sekitar 81 req/s. Durasi rekaman 1.348 detik, termasuk waktu aplikasi menganggur
dan beberapa percobaan sebelum beban utama.

| Temuan | Bukti | Tindakan | Hasil sesudah |
|---|---|---|---|
| Tidak ada hotspot CPU. Metode teratas cuma 1,78% (`ConcurrentHashMap.get`), sisanya di bawah 1,1% dan semuanya kode Spring/Hibernate | `jfr view hot-methods` | Tidak ada yang perlu diubah | - |
| Alokasi memori terbesar datang dari pemuatan kelas dari fat jar (`Arrays.copyOfRange` 19,5%, `JarUrlConnection.open`, `URLClassPath$Loader`), bukan dari proses request | `jfr view allocation-by-site` | Tidak ada, ini biaya startup sekali | - |
| GC sehat: 47 jeda, total 342 ms dalam 1.348 detik, jeda terpanjang 27,6 ms | `jfr view gc-pauses` | Tidak ada | - |
| `ApiException` dilempar 3.094 kali (lewat `JwtValidator.unauthorized()`) dan tiap lemparan bikin stack trace penuh (`Throwable.fillInStackTrace`), padahal exception ini cuma dipakai buat alur 401/403/404/409 | `jfr view exception-by-type` dan `exception-by-site` | `ApiException` diubah pakai `super(message, null, false, false)` supaya stack trace tidak dibuat | Belum direkam ulang. Cek lagi apakah `fillInStackTrace` hilang dari `allocation-by-site` |
| `ClassNotFoundException` 3.819 kali di `BuiltinClassLoader.loadClass` dan `NoSuchMethodError` di `MethodHandleNatives.resolve` | `jfr view exception-by-type` | Tidak ada, ini normal waktu startup Spring Boot (cek kelas opsional) dan proses linking JDK | - |
