package id.ac.ui.cs.apap.simbg3.service;

import id.ac.ui.cs.apap.simbg3.api.ApiException;
import id.ac.ui.cs.apap.simbg3.dto.SekolahDetailView;
import id.ac.ui.cs.apap.simbg3.dto.SekolahView;
import id.ac.ui.cs.apap.simbg3.dto.UpdateSekolahPayload;
import id.ac.ui.cs.apap.simbg3.model.*;
import id.ac.ui.cs.apap.simbg3.repository.*;
import id.ac.ui.cs.apap.simbg3.security.Actor;
import id.ac.ui.cs.apap.simbg3.security.ActorContext;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class SekolahService {
    private final SekolahRepository sekolahRepo;
    private final DapurRepository dapurRepo;
    private final PengirimanRepository pengirimanRepo;
    private final RiwayatStatusPengirimanRepository historyRepo;

    public SekolahService(SekolahRepository sekolahRepo, DapurRepository dapurRepo,
                          PengirimanRepository pengirimanRepo,
                          RiwayatStatusPengirimanRepository historyRepo) {
        this.sekolahRepo = sekolahRepo;
        this.dapurRepo = dapurRepo;
        this.pengirimanRepo = pengirimanRepo;
        this.historyRepo = historyRepo;
    }

    @Transactional(readOnly = true)
    public List<SekolahView> findAll() {
        Actor actor = ActorContext.require();
        return sekolahRepo.findAll().stream().filter(school -> inScope(actor, school))
                .map(SekolahView::from).toList();
    }

    @Transactional(readOnly = true)
    public SekolahDetailView findById(String id) {
        return findById(id, null, false);
    }

    @Transactional(readOnly = true)
    public SekolahDetailView findById(String id, java.util.Map<String, Object> recipients, boolean recipientsAvailable) {
        Sekolah school = requireSchool(id);
        requireScope(ActorContext.require(), school);
        return SekolahDetailView.from(school,
                pengirimanRepo.findBySekolah_IdOrderByJadwal_TanggalDistribusiDesc(id), recipients, recipientsAvailable);
    }

    @Transactional(readOnly = true)
    public Sekolah requireSchool(String id) {
        return sekolahRepo.findById(id).orElseThrow(() ->
                new ApiException(HttpStatus.NOT_FOUND, "Sekolah tidak ditemukan"));
    }

    @Transactional
    public SekolahView updateAssignment(UpdateSekolahPayload payload) {
        Actor actor = ActorContext.require();
        Sekolah school = requireSchool(payload.id());
        requireScopeForUpdate(actor, school, payload.dapurId());
        if (school.getStatus() == StatusSekolah.NONAKTIF)
            throw new ApiException(HttpStatus.CONFLICT, "Sekolah Nonaktif tidak dapat dikonfigurasi");
        Dapur kitchen = dapurRepo.findById(payload.dapurId()).orElseThrow(() ->
                new ApiException(HttpStatus.NOT_FOUND, "Dapur tidak ditemukan"));
        if (!"AKTIF".equalsIgnoreCase(kitchen.getStatus()))
            throw new ApiException(HttpStatus.CONFLICT, "Dapur Nonaktif tidak dapat dipilih");
        Integer portions = payload.kebutuhanPorsiHarian();
        if (portions == null || portions <= 0 || portions > kitchen.getKapasitasProduksiHarian())
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Kebutuhan porsi harus lebih dari 0 dan tidak melebihi kapasitas produksi dapur");
        String currentKitchenId = school.getDapur() == null ? null : school.getDapur().getId();
        if (!payload.dapurId().equals(currentKitchenId) && hasActiveDelivery(school.getId()))
            throw new ApiException(HttpStatus.CONFLICT,
                    "Dapur sekolah tidak dapat diubah selama ada pengiriman aktif");
        school.setDapur(kitchen);
        school.setKebutuhanPorsiHarian(portions);
        school.setNamaKontak(payload.namaKontak());
        school.setTeleponKontak(payload.teleponKontak());
        return SekolahView.from(sekolahRepo.save(school));
    }

    @Transactional
    public SekolahView upsertFromMbg2(String id, String npsn, String name, String level, String address,
                                      String status, String operatorId,
                                      java.time.OffsetDateTime updatedAt) {
        Sekolah school = sekolahRepo.findById(id).orElseGet(() -> {
            Sekolah created = new Sekolah();
            created.setId(id);
            return created;
        });
        school.setNpsn(npsn);
        school.setNamaSekolah(name);
        school.setJenjang(level);
        school.setAlamat(address);
        school.setStatus("AKTIF".equalsIgnoreCase(status) ? StatusSekolah.AKTIF : StatusSekolah.NONAKTIF);
        school.setOperatorSekolahId(operatorId);
        school.setUpdatedAtMbg2(updatedAt);
        return SekolahView.from(sekolahRepo.save(school));
    }

    private boolean hasActiveDelivery(String id) {
        return pengirimanRepo.existsBySekolah_IdAndStatusIn(id,
                List.of(StatusPengiriman.DIJADWALKAN, StatusPengiriman.DALAM_PERJALANAN));
    }

    private boolean inScope(Actor actor, Sekolah school) {
        String assignedKitchen = school.getDapur() == null ? null : school.getDapur().getId();
        return switch (actor.role()) {
            case "ADMIN", "KOORDINATOR_BGN" -> true;
            case "KEPALA_SPPG" -> assignedKitchen != null && actor.dapurId().equals(assignedKitchen);
            case "PETUGAS_SPPG" -> actor.dapurId().equals(assignedKitchen);
            case "OPERATOR_SEKOLAH" -> actor.sekolahId() != null ? actor.sekolahId().equals(school.getId())
                    : actor.id().equals(school.getOperatorSekolahId());
            default -> false;
        };
    }

    private void requireScope(Actor actor, Sekolah school) {
        if (!inScope(actor, school)) throw forbidden();
    }

    private void requireScopeForUpdate(Actor actor, Sekolah school, String targetKitchen) {
        if ("KEPALA_SPPG".equals(actor.role()) && (!actor.dapurId().equals(targetKitchen)
                || school.getDapur() == null || !actor.dapurId().equals(school.getDapur().getId()))) throw forbidden();
        if (!List.of("ADMIN", "KOORDINATOR_BGN", "KEPALA_SPPG").contains(actor.role())) throw forbidden();
        if ("KEPALA_SPPG".equals(actor.role()) && school.getDapur() != null
                && !actor.dapurId().equals(school.getDapur().getId())) throw forbidden();
    }

    private ApiException forbidden() {
        return new ApiException(HttpStatus.FORBIDDEN, "Anda tidak memiliki akses ke resource ini.");
    }
}
