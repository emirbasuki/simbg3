package id.ac.ui.cs.apap.simbg3.school;

import id.ac.ui.cs.apap.simbg3.api.ApiException;
import id.ac.ui.cs.apap.simbg3.client.Mbg2Client;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

@Service
public class SekolahSyncService {
    private static final Logger log = LoggerFactory.getLogger(SekolahSyncService.class);
    private final SekolahRepository repository;
    private final Mbg2Client mbg2Client;
    private final AtomicBoolean syncing = new AtomicBoolean(false);

    public SekolahSyncService(SekolahRepository repository, Mbg2Client mbg2Client) {
        this.repository = repository;
        this.mbg2Client = mbg2Client;
    }

    @Transactional
    public Map<String, Object> synchronize(boolean full, boolean manual) {
        if (!syncing.compareAndSet(false, true)) {
            if (manual) throw new ApiException(HttpStatus.CONFLICT, "Sinkronisasi sedang berjalan");
            return Map.of("jumlahDitambahkan", 0, "jumlahDiperbarui", 0,
                    "waktuSinkron", OffsetDateTime.now(), "dilewati", true);
        }
        try {
            OffsetDateTime cursor = full ? null : repository.findAll().stream()
                    .map(Sekolah::getUpdatedAtMbg2).filter(t -> t != null)
                    .max(OffsetDateTime::compareTo).orElse(null);
            List<Map<String, Object>> remote = mbg2Client.getSchools(cursor);
            int added = 0;
            int updated = 0;
            for (Map<String, Object> row : remote) {
                String id = text(row, "id");
                if (id == null || !id.matches("SKL\\d{4}")) continue;
                boolean exists = repository.existsById(id);
                Sekolah school = repository.findById(id).orElseGet(() -> new Sekolah(id));
                school.syncIdentity(text(row, "npsn"), first(row, "namaSekolah", "nama"),
                        text(row, "jenjang"), text(row, "alamat"),
                        normalizeStatus(first(row, "statusMitra", "status")),
                        text(row, "operatorSekolahId"), date(row.get("updatedAt")));
                repository.save(school);
                if (exists) updated++; else added++;
            }
            return Map.of("jumlahDitambahkan", added, "jumlahDiperbarui", updated,
                    "waktuSinkron", OffsetDateTime.now());
        } catch (ApiException exception) {
            if (manual) throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Layanan sekolah tidak tersedia");
            log.warn("Sinkronisasi sekolah gagal; replika terakhir tetap digunakan: {}", exception.getMessage());
            return Map.of("jumlahDitambahkan", 0, "jumlahDiperbarui", 0,
                    "waktuSinkron", OffsetDateTime.now(), "gagal", true);
        } finally {
            syncing.set(false);
        }
    }

    @Scheduled(fixedDelayString = "#{${app.sync.master-interval-minutes:5} * 60000}")
    public void scheduledSync() { synchronize(false, false); }

    private String text(Map<String, Object> row, String key) {
        Object value = row.get(key);
        return value == null ? null : value.toString();
    }
    private String first(Map<String, Object> row, String a, String b) {
        String value = text(row, a);
        return value == null ? text(row, b) : value;
    }
    private String normalizeStatus(String value) {
        return value != null && value.equalsIgnoreCase("AKTIF") ? "AKTIF" : "NONAKTIF";
    }
    private OffsetDateTime date(Object value) {
        if (value == null) return null;
        try { return OffsetDateTime.parse(value.toString()); }
        catch (DateTimeParseException ignored) { return null; }
    }
}
