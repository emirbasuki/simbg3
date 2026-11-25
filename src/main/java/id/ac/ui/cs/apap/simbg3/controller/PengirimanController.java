package id.ac.ui.cs.apap.simbg3.controller;

import id.ac.ui.cs.apap.simbg3.dto.*;
import id.ac.ui.cs.apap.simbg3.service.AlokasiService;
import id.ac.ui.cs.apap.simbg3.service.PengirimanService;
import id.ac.ui.cs.apap.simbg3.security.RequireRoles;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/pengiriman")
public class PengirimanController {
    private final PengirimanService service;
    private final AlokasiService alokasiService;

    public PengirimanController(PengirimanService service, AlokasiService alokasiService) {
        this.service = service;
        this.alokasiService = alokasiService;
    }

    @GetMapping
    @RequireRoles({"ADMIN", "KOORDINATOR_BGN", "KEPALA_SPPG", "PETUGAS_SPPG", "OPERATOR_SEKOLAH"})
    public ApiResponse<List<PengirimanView>> all(@RequestParam(required = false) String status,
            @RequestParam(required = false) String dapurId, @RequestParam(required = false) String q) {
        return ApiResponse.ok(service.all().stream()
                .filter(p -> status == null || p.status().name().equalsIgnoreCase(status))
                .filter(p -> dapurId == null || dapurId.equals(p.dapurId()))
                .filter(p -> q == null || q.isBlank() || contains(p.id(), q)
                        || contains(p.sekolah().namaSekolah(), q) || contains(p.sekolah().npsn(), q))
                .toList());
    }

    private boolean contains(String value, String term) {
        return value != null && value.toLowerCase(java.util.Locale.ROOT)
                .contains(term.toLowerCase(java.util.Locale.ROOT));
    }

    @GetMapping("/antrian-konfirmasi")
    @RequireRoles({"ADMIN", "KOORDINATOR_BGN", "KEPALA_SPPG", "PETUGAS_SPPG"})
    public ApiResponse<List<PengirimanView>> waiting() {
        return ApiResponse.ok(service.waiting());
    }

    @PostMapping("/create")
    @RequireRoles({"PETUGAS_SPPG"})
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<PengirimanMutationView> create(@Valid @RequestBody CreatePengirimanPayload body) {
        PengirimanView created = alokasiService.create(
                body.jadwalId(),
                new AlokasiPayload(body.sekolahId(), body.jumlahPorsiDikirim()));
        return ApiResponse.created(service.getMutationView(created.id()));
    }

    @PutMapping("/update")
    @RequireRoles({"PETUGAS_SPPG"})
    public ApiResponse<PengirimanMutationView> update(@Valid @RequestBody UpdatePengirimanPayload body) {
        alokasiService.changeAmount(body.id(), body.jumlahPorsiDikirim());
        return ApiResponse.ok(service.getMutationView(body.id()));
    }

    @DeleteMapping("/{id}/batalkan")
    @RequireRoles({"PETUGAS_SPPG"})
    public ApiResponse<PengirimanMutationView> cancel(@PathVariable String id) {
        alokasiService.cancel(id, "Alokasi dibatalkan");
        return ApiResponse.ok(service.getMutationView(id));
    }

    @DeleteMapping("/{id}/draft")
    @RequireRoles({"PETUGAS_SPPG"})
    public ApiResponse<PengirimanView> removeDraftAllocation(@PathVariable String id) {
        return ApiResponse.ok(alokasiService.removeDraftAllocation(id));
    }

    @GetMapping("/{id}")
    @RequireRoles({"ADMIN", "KOORDINATOR_BGN", "KEPALA_SPPG", "PETUGAS_SPPG", "OPERATOR_SEKOLAH"})
    public ApiResponse<PengirimanDetailView> get(@PathVariable String id) {
        return ApiResponse.ok(service.get(id));
    }

    @PutMapping("/berangkat")
    @RequireRoles({"PETUGAS_SPPG"})
    public ApiResponse<PengirimanMutationView> dispatch(@Valid @RequestBody DispatchPengirimanPayload body) {
        service.dispatch(body.id(), new KeberangkatanPayload(body.kurirId(), body.waktuBerangkat()));
        return ApiResponse.ok(service.getMutationView(body.id()));
    }

    @PutMapping("/gagal")
    @RequireRoles({"PETUGAS_SPPG"})
    public ApiResponse<PengirimanMutationView> fail(@Valid @RequestBody FailPengirimanPayload body) {
        service.fail(body.id(), body.alasan());
        return ApiResponse.ok(service.getMutationView(body.id()));
    }

    @PostMapping("/{id}/berangkat")
    @RequireRoles({"PETUGAS_SPPG"})
    public ApiResponse<PengirimanDetailView> dispatch(
            @PathVariable String id,
            @Valid @RequestBody KeberangkatanPayload body) {
        return ApiResponse.ok(service.dispatch(id, body));
    }

    @PostMapping("/{id}/gagal")
    @RequireRoles({"PETUGAS_SPPG"})
    public ApiResponse<PengirimanDetailView> fail(
            @PathVariable String id,
            @Valid @RequestBody AlasanPayload body) {
        return ApiResponse.ok(service.fail(id, body.alasan()));
    }
}
