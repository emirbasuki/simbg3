package id.ac.ui.cs.apap.simbg3.service;

import id.ac.ui.cs.apap.simbg3.api.ApiException;
import id.ac.ui.cs.apap.simbg3.client.Mbg2Client;
import id.ac.ui.cs.apap.simbg3.model.Sekolah;
import id.ac.ui.cs.apap.simbg3.model.Pengiriman;
import id.ac.ui.cs.apap.simbg3.model.RiwayatStatusPengiriman;
import id.ac.ui.cs.apap.simbg3.model.StatusJadwal;
import id.ac.ui.cs.apap.simbg3.model.StatusPengiriman;
import id.ac.ui.cs.apap.simbg3.model.StatusSekolah;
import id.ac.ui.cs.apap.simbg3.repository.SekolahRepository;
import id.ac.ui.cs.apap.simbg3.repository.DapurRepository;
import id.ac.ui.cs.apap.simbg3.repository.PengirimanRepository;
import id.ac.ui.cs.apap.simbg3.repository.RiwayatStatusPengirimanRepository;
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
public class SchoolSyncService {
    private static final Logger log = LoggerFactory.getLogger(SchoolSyncService.class);
    private final SekolahRepository repository;
    private final Mbg2Client mbg2Client;
    private final PengirimanRepository shipments;
    private final RiwayatStatusPengirimanRepository histories;
    private final DapurRepository dapurs;
    private final AtomicBoolean running = new AtomicBoolean();

    public SchoolSyncService(SekolahRepository repository, Mbg2Client mbg2Client,
                             PengirimanRepository shipments, RiwayatStatusPengirimanRepository histories,
                             DapurRepository dapurs) {
        this.repository = repository;
        this.mbg2Client = mbg2Client;
        this.shipments = shipments;
        this.histories = histories;
        this.dapurs = dapurs;
    }

    @Transactional
    public Map<String, Object> synchronize(boolean full, boolean manual) {
        if (!running.compareAndSet(false, true)) {
            if (manual) throw new ApiException(HttpStatus.CONFLICT, "Sinkronisasi sedang berjalan");
            return Map.of("jumlahDitambahkan", 0, "jumlahDiperbarui", 0,
                    "waktuSinkron", OffsetDateTime.now(), "dilewati", true);
        }
        try {
            OffsetDateTime cursor = full ? null : repository.findAll().stream()
                    .map(Sekolah::getUpdatedAtMbg2).filter(value -> value != null)
                    .max(OffsetDateTime::compareTo).orElse(null);
            List<Map<String, Object>> rows = mbg2Client.getSchools(cursor);
            int added = 0;
            int updated = 0;
            for (Map<String, Object> row : rows) {
                String id = text(row, "id");
                if (id == null || !id.matches("SKL\\d{4}")) continue;
                boolean exists = repository.existsById(id);
                Sekolah school = repository.findById(id).orElseGet(() -> {
                    Sekolah created = new Sekolah();
                    created.setId(id);
                    return created;
                });
                var oldStatus = school.getStatus();
                String status = text(row, "statusMitra");
                if (status == null) status = text(row, "status");
                schoolServiceUpsert(school, row, status);
                seedLocalAssignment(school);
                repository.save(school);
                if (oldStatus == StatusSekolah.AKTIF && school.getStatus() == StatusSekolah.NONAKTIF) {
                    cancelDraftDeliveries(school);
                }
                if (exists) updated++; else added++;
            }
            return Map.of("jumlahDitambahkan", added, "jumlahDiperbarui", updated,
                    "waktuSinkron", OffsetDateTime.now());
        } catch (RuntimeException exception) {
            if (manual) throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Layanan MBG2 tidak tersedia");
            log.warn("Sinkronisasi sekolah gagal; replika terakhir tetap digunakan", exception);
            return Map.of("jumlahDitambahkan", 0, "jumlahDiperbarui", 0,
                    "waktuSinkron", OffsetDateTime.now(), "gagal", true);
        } finally {
            running.set(false);
        }
    }

    @Transactional
    public void synchronizeOne(Map<String,Object> row) {
        String id=text(row,"id");
        if(id==null||!id.matches("SKL\\d{4}"))throw new ApiException(HttpStatus.BAD_REQUEST,"ID sekolah tidak valid");
        Sekolah school=repository.findById(id).orElseGet(()->{Sekolah created=new Sekolah();created.setId(id);return created;});
        StatusSekolah oldStatus=school.getStatus();
        String status=text(row,"statusMitra");if(status==null)status=text(row,"status");
        schoolServiceUpsert(school,row,status);seedLocalAssignment(school);repository.save(school);
        if(oldStatus==StatusSekolah.AKTIF&&school.getStatus()==StatusSekolah.NONAKTIF)cancelDraftDeliveries(school);
    }

    @Scheduled(fixedDelayString = "#{${app.sync.master-interval-minutes:5} * 60000}")
    public void scheduledSync() { synchronize(false, false); }

    private String text(Map<String, Object> row, String key) {
        Object value = row.get(key);
        return value == null ? null : value.toString();
    }

    private void schoolServiceUpsert(Sekolah school, Map<String, Object> row, String status) {
        school.setNpsn(text(row, "npsn"));
        String name = text(row, "namaSekolah");
        school.setNamaSekolah(name == null ? text(row, "nama") : name);
        String level=text(row,"jenjang");
        school.setJenjang("SMA/SMK".equalsIgnoreCase(level)?"SMA_SMK":level);
        school.setAlamat(address(row));
        school.setStatus("AKTIF".equalsIgnoreCase(status)
                ? id.ac.ui.cs.apap.simbg3.model.StatusSekolah.AKTIF
                : id.ac.ui.cs.apap.simbg3.model.StatusSekolah.NONAKTIF);
        school.setOperatorSekolahId(text(row, "operatorSekolahId"));
        school.setUpdatedAtMbg2(parseDate(text(row, "updatedAt")));
        school.setTerakhirSinkronAt(OffsetDateTime.now());
    }

    private String address(Map<String,Object> row) {
        String direct=text(row,"alamat");
        if(direct!=null&&!direct.isBlank())return direct;
        return java.util.stream.Stream.of(part(row,"jalan"),part(row,"desa"),part(row,"kecamatan"),
                part(row,"kota"),part(row,"provinsi")).filter(value->value!=null&&!value.isBlank())
                .collect(java.util.stream.Collectors.joining(", "));
    }

    private String part(Map<String,Object> row,String key) {
        Object value=row.get(key);
        if(value instanceof Map<?,?> nested) {
            Object nama=nested.get("nama"); if(nama==null)nama=nested.get("name");
            return nama==null?null:nama.toString();
        }
        if(value==null)value=row.get("nama"+Character.toUpperCase(key.charAt(0))+key.substring(1));
        return value==null?null:value.toString();
    }

    private void seedLocalAssignment(Sekolah school) {
        if(school.getDapur()!=null)return;
        dapurs.findAll().stream().filter(d->"AKTIF".equalsIgnoreCase(d.getStatus())).findFirst().ifPresent(d->{
            school.setDapur(d);
            school.setKebutuhanPorsiHarian(Math.min(100,d.getKapasitasProduksiHarian()));
        });
    }

    private OffsetDateTime parseDate(String value) {
        if (value == null) return null;
        try { return OffsetDateTime.parse(value); }
        catch (DateTimeParseException exception) { return null; }
    }

    private void cancelDraftDeliveries(Sekolah school) {
        for (Pengiriman shipment : shipments.findBySekolah_IdOrderByJadwal_TanggalDistribusiDesc(school.getId())) {
            if (shipment.getStatus() != StatusPengiriman.DIJADWALKAN
                    || shipment.getJadwal().getStatus() != StatusJadwal.DRAF) continue;
            shipment.setStatus(StatusPengiriman.DIBATALKAN);
            shipment.getJadwal().setTotalPorsiDialokasikan(Math.max(0,
                    shipment.getJadwal().getTotalPorsiDialokasikan() - shipment.getJumlahPorsiDikirim()));
            RiwayatStatusPengiriman history = new RiwayatStatusPengiriman();
            history.setId(nextHistoryId());
            history.setPengiriman(shipment);
            history.setStatusSebelumnya(StatusPengiriman.DIJADWALKAN);
            history.setStatusBaru(StatusPengiriman.DIBATALKAN);
            history.setKeterangan("Sekolah dinonaktifkan di MBG2");
            history.setDilakukanOleh("SISTEM");
            history.setNamaPelaku("SISTEM");
            history.setRolePengubah("SISTEM");
            history.setSumber("SISTEM");
            histories.save(history);
        }
    }

    private String nextHistoryId() {
        String id;
        do { id = "RSP%04d".formatted(java.util.concurrent.ThreadLocalRandom.current().nextInt(10000)); }
        while (histories.existsById(id));
        return id;
    }
}
