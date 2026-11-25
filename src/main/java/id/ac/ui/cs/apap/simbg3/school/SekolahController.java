package id.ac.ui.cs.apap.simbg3.school;

import id.ac.ui.cs.apap.simbg3.api.ApiException;
import id.ac.ui.cs.apap.simbg3.api.BaseResponse;
import id.ac.ui.cs.apap.simbg3.client.Mbg2Client;
import id.ac.ui.cs.apap.simbg3.dapur.Dapur;
import id.ac.ui.cs.apap.simbg3.dapur.DapurService;
import id.ac.ui.cs.apap.simbg3.security.Actor;
import id.ac.ui.cs.apap.simbg3.security.ActorContext;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/sekolah")
@Validated
public class SekolahController {
    private final SekolahRepository repository;
    private final SekolahSyncService syncService;
    private final DapurService dapurService;
    private final Mbg2Client mbg2Client;

    public SekolahController(SekolahRepository repository, SekolahSyncService syncService,
                             DapurService dapurService, Mbg2Client mbg2Client) {
        this.repository = repository;
        this.syncService = syncService;
        this.dapurService = dapurService;
        this.mbg2Client = mbg2Client;
    }

    @PostMapping("/sinkron")
    public BaseResponse<Map<String, Object>> synchronize() {
        ActorContext.requireRole("ADMIN");
        return BaseResponse.of(200, "Sinkronisasi sekolah berhasil",
                syncService.synchronize(true, true));
    }

    @GetMapping
    public BaseResponse<List<Sekolah>> list(@RequestParam(required = false) String status,
            @RequestParam(required = false) String jenjang,
            @RequestParam(required = false) String dapurId,
            @RequestParam(required = false) String penugasan,
            @RequestParam(required = false, name = "q") String query) {
        Actor actor = ActorContext.require();
        requireSupportedRole(actor);
        List<Sekolah> data = repository.findAll().stream()
                .filter(school -> inScope(actor, school))
                .filter(school -> status == null || school.getStatus().equalsIgnoreCase(status))
                .filter(school -> jenjang == null || (school.getJenjang() != null
                        && school.getJenjang().equalsIgnoreCase(jenjang)))
                .filter(school -> dapurId == null || dapurId.equals(school.getDapurId()))
                .filter(school -> penugasan == null || ("SUDAH_DITUGASKAN".equalsIgnoreCase(penugasan)
                        ? school.getDapurId() != null : school.getDapurId() == null))
                .filter(school -> query == null || query.isBlank()
                        || contains(school.getNamaSekolah(), query) || contains(school.getNpsn(), query))
                .toList();
        return BaseResponse.of(200, "Daftar sekolah berhasil diambil", data);
    }

    @GetMapping("/{id}")
    public BaseResponse<Sekolah> detail(@PathVariable String id) {
        Actor actor = ActorContext.require();
        requireSupportedRole(actor);
        Sekolah school = repository.findById(id).orElseThrow(() ->
                new ApiException(HttpStatus.NOT_FOUND, "Sekolah tidak ditemukan"));
        if (!inScope(actor, school)) throw forbidden();
        return BaseResponse.of(200, "Detail sekolah berhasil diambil", school);
    }

    @PutMapping("/update")
    public BaseResponse<Sekolah> assign(@Valid @RequestBody SekolahAssignmentRequest request) {
        Actor actor = ActorContext.require();
        ActorContext.requireRole("ADMIN", "KOORDINATOR_BGN", "KEPALA_SPPG");
        Sekolah school = repository.findById(request.id()).orElseThrow(() ->
                new ApiException(HttpStatus.NOT_FOUND, "Sekolah tidak ditemukan"));
        if ("NONAKTIF".equalsIgnoreCase(school.getStatus())) {
            throw new ApiException(HttpStatus.CONFLICT, "Sekolah Nonaktif tidak dapat dikonfigurasi");
        }
        Dapur kitchen = dapurService.findById(request.dapurId());
        if (!"AKTIF".equals(kitchen.getStatus()))
            throw new ApiException(HttpStatus.CONFLICT, "Dapur Nonaktif tidak dapat dipilih");
        if ("KEPALA_SPPG".equals(actor.role()) && !actor.dapurId().equals(request.dapurId()))
            throw forbidden();
        if (request.kebutuhanPorsiHarian() == null || request.kebutuhanPorsiHarian() <= 0
                || request.kebutuhanPorsiHarian() > kitchen.getKapasitasProduksiHarian()) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Kebutuhan porsi harus lebih dari 0 dan tidak melebihi kapasitas dapur");
        }
        school.assign(request.dapurId(), request.kebutuhanPorsiHarian(),
                request.namaKontak(), request.teleponKontak());
        return BaseResponse.of(200, "Konfigurasi distribusi sekolah berhasil diperbarui",
                repository.save(school));
    }

    @GetMapping("/{id}/rekap-penerima")
    public BaseResponse<Map<String, Object>> recipientSummary(@PathVariable String id) {
        Actor actor = ActorContext.require();
        requireSupportedRole(actor);
        Sekolah school = repository.findById(id).orElseThrow(() ->
                new ApiException(HttpStatus.NOT_FOUND, "Sekolah tidak ditemukan"));
        if (!inScope(actor, school)) throw forbidden();
        return BaseResponse.of(200, "Rekap penerima aktif berhasil diambil",
                mbg2Client.getActiveRecipientSummary(id));
    }

    private boolean inScope(Actor actor, Sekolah school) {
        return switch (actor.role()) {
            case "ADMIN", "KOORDINATOR_BGN" -> true;
            case "KEPALA_SPPG" -> school.getDapurId() == null || actor.dapurId().equals(school.getDapurId());
            case "PETUGAS_SPPG" -> actor.dapurId().equals(school.getDapurId());
            case "OPERATOR_SEKOLAH" -> actor.id().equals(school.getOperatorSekolahId());
            default -> false;
        };
    }

    private void requireSupportedRole(Actor actor) {
        if (!List.of("ADMIN", "KOORDINATOR_BGN", "KEPALA_SPPG", "PETUGAS_SPPG",
                "OPERATOR_SEKOLAH").contains(actor.role())) throw forbidden();
    }

    private boolean contains(String value, String query) {
        return value != null && value.toLowerCase().contains(query.toLowerCase());
    }
    private ApiException forbidden() {
        return new ApiException(HttpStatus.FORBIDDEN, "Anda tidak memiliki akses ke resource ini.");
    }
}
