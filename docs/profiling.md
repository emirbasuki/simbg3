# Profiling simbg3 (Java Flight Recorder)

Profiling memakai JFR yang sudah ada di JDK 25, tanpa tambahan library.

## 1. Rekam saat beban berjalan
Jalankan simbg3 dengan perekaman (lokal):
```
JAVA_TOOL_OPTIONS="-XX:StartFlightRecording=filename=simbg3.jfr,settings=profile,maxsize=200m" ./gradlew bootRun
```
(PowerShell: `$env:JAVA_TOOL_OPTIONS="-XX:StartFlightRecording=filename=simbg3.jfr,settings=profile,maxsize=200m"`)

Bersamaan, jalankan load test (`loadtest/run-load.sh`) agar ada beban nyata. Hentikan simbg3 dengan Ctrl+C
agar file `simbg3.jfr` tertulis. Di server (kontainer), rekam sementara dengan
`docker exec simbg3 jcmd 1 JFR.start duration=120s filename=/tmp/simbg3.jfr`, lalu `docker cp simbg3:/tmp/simbg3.jfr .`.

## 2. Analisis
- Buka `simbg3.jfr` di JDK Mission Control, atau pakai CLI:
  - `jfr summary simbg3.jfr`
  - `jfr print --events jdk.ExecutionSample simbg3.jfr | head -100` (method terpanas, CPU)
  - `jfr print --events jdk.GarbageCollection simbg3.jfr` (jeda GC)
  - `jfr print --events jdk.JavaMonitorEnter,jdk.ThreadPark simbg3.jfr` (kontensi)
- Cocokkan dengan Grafana (`monitoring/`): CPU, heap, thread, dan pool koneksi pada rentang waktu yang sama.

## 3. Catat temuan
| Temuan | Bukti (screenshot/metrik) | Tindakan perbaikan | Hasil sesudah |
|---|---|---|---|
| (mis. method X paling banyak ExecutionSample) | | | |

Contoh area yang layak diperiksa di simbg3: query daftar jadwal/sekolah (N+1 pada relasi JPA),
pemanggilan MBG1/MBG2 per sekolah saat validasi menu, serta pembuatan `Random` baru pada pembangkit ID.
