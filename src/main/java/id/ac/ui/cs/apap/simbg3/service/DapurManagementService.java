package id.ac.ui.cs.apap.simbg3.service;

import id.ac.ui.cs.apap.simbg3.api.ApiException;
import id.ac.ui.cs.apap.simbg3.client.Mbg4Notifier;
import id.ac.ui.cs.apap.simbg3.dto.DapurPayload;
import id.ac.ui.cs.apap.simbg3.dto.DapurView;
import id.ac.ui.cs.apap.simbg3.model.Dapur;
import id.ac.ui.cs.apap.simbg3.model.StatusJadwal;
import id.ac.ui.cs.apap.simbg3.model.StatusPengiriman;
import id.ac.ui.cs.apap.simbg3.repository.DapurRepository;
import id.ac.ui.cs.apap.simbg3.repository.JadwalDistribusiRepository;
import id.ac.ui.cs.apap.simbg3.repository.PengirimanRepository;
import id.ac.ui.cs.apap.simbg3.repository.SekolahRepository;
import id.ac.ui.cs.apap.simbg3.security.ActorContext;
import id.ac.ui.cs.apap.simbg3.security.DataScope;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DapurManagementService {
    private final DapurRepository dapurs;
    private final JadwalDistribusiRepository schedules;
    private final SekolahRepository schools;
    private final PengirimanRepository shipments;
    private final Mbg4Notifier notifier;

    public DapurManagementService(DapurRepository dapurs, JadwalDistribusiRepository schedules,
            SekolahRepository schools, PengirimanRepository shipments, Mbg4Notifier notifier) {
        this.dapurs = dapurs; this.schedules = schedules; this.schools = schools;
        this.shipments = shipments; this.notifier = notifier;
    }

    @Transactional(readOnly = true)
    public List<DapurView> all() {
        var actor = ActorContext.require();
        return dapurs.findAll().stream().filter(d -> DataScope.canAccessKitchen(actor, d.getId()))
                .map(DapurView::from).toList();
    }

    @Transactional(readOnly = true)
    public DapurView get(String id) {
        var dapur = require(id);
        DataScope.requireKitchen(ActorContext.require(), id);
        return DapurView.from(dapur);
    }

    @Transactional
    public DapurView create(DapurPayload body) {
        ActorContext.requireRole("ADMIN");
        Dapur dapur = new Dapur(); dapur.setId(nextId()); apply(dapur, body); dapur.setStatus("AKTIF");
        DapurView view = DapurView.from(dapurs.save(dapur)); notifier.notifyChanged(view); return view;
    }

    @Transactional
    public DapurView update(String id, DapurPayload body) {
        ActorContext.requireRole("ADMIN");
        Dapur dapur = require(id);
        int activeScheduleCapacity = schedules.existsByDapur_IdAndStatusIn(id, List.of(StatusJadwal.DRAF, StatusJadwal.FINAL))
                ? schedules.findAll().stream().filter(s -> s.getDapur().getId().equals(id)
                        && List.of(StatusJadwal.DRAF, StatusJadwal.FINAL).contains(s.getStatus()))
                        .mapToInt(s -> s.getTotalPorsiTersedia() == null ? 0 : s.getTotalPorsiTersedia()).max().orElse(0) : 0;
        int schoolNeed = schools.findByDapur_Id(id).stream().mapToInt(s -> s.getKebutuhanPorsiHarian() == null ? 0 : s.getKebutuhanPorsiHarian()).max().orElse(0);
        if (body.kapasitasProduksiHarian() < Math.max(activeScheduleCapacity, schoolNeed))
            throw new ApiException(HttpStatus.CONFLICT, "Kapasitas tidak boleh di bawah jadwal aktif atau kebutuhan sekolah");
        apply(dapur, body);
        DapurView view = DapurView.from(dapurs.save(dapur)); notifier.notifyChanged(view); return view;
    }

    @Transactional
    public DapurView deactivate(String id) {
        ActorContext.requireRole("ADMIN");
        Dapur dapur = require(id);
        boolean activeSchedule = schedules.existsByDapur_IdAndStatusIn(id, List.of(StatusJadwal.DRAF, StatusJadwal.FINAL));
        boolean activeShipment = shipments.findAll().stream().anyMatch(s -> id.equals(s.getDapurId() == null
                ? s.getJadwal().getDapur().getId() : s.getDapurId())
                && List.of(StatusPengiriman.DIJADWALKAN, StatusPengiriman.DALAM_PERJALANAN).contains(s.getStatus()));
        if (activeSchedule || activeShipment)
            throw new ApiException(HttpStatus.CONFLICT, "Dapur masih memiliki jadwal atau pengiriman aktif");
        if (!"NONAKTIF".equalsIgnoreCase(dapur.getStatus())) dapur.setStatus("NONAKTIF");
        DapurView view = DapurView.from(dapurs.save(dapur)); notifier.notifyChanged(view); return view;
    }

    private Dapur require(String id) {
        return dapurs.findById(id).orElseThrow(() -> new NoSuchElementException("Dapur tidak ditemukan"));
    }

    private void apply(Dapur dapur, DapurPayload body) {
        if (body.kapasitasProduksiHarian() == null || body.kapasitasProduksiHarian() <= 100)
            throw new ApiException(HttpStatus.BAD_REQUEST, "Kapasitas produksi harian harus lebih dari 100");
        dapur.setNamaDapur(body.namaDapur()); dapur.setAlamat(body.alamat()); dapur.setWilayah(body.wilayah());
        dapur.setKapasitasProduksiHarian(body.kapasitasProduksiHarian());
        dapur.setNamaPenanggungJawab(body.namaPenanggungJawab()); dapur.setTelepon(body.telepon());
    }

    private String nextId() {
        String id;
        do { id = "DPR%04d".formatted(ThreadLocalRandom.current().nextInt(10000)); }
        while (dapurs.existsById(id));
        return id;
    }
}
