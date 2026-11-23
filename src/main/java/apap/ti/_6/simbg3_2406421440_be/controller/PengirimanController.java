package apap.ti._6.simbg3_2406421440_be.controller;

import apap.ti._6.simbg3_2406421440_be.dto.*;
import apap.ti._6.simbg3_2406421440_be.service.AlokasiService;
import apap.ti._6.simbg3_2406421440_be.service.PengirimanService;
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
    public ApiResponse<List<PengirimanView>> all() {
        return ApiResponse.ok(service.all());
    }

    @GetMapping("/antrian-konfirmasi")
    public ApiResponse<List<PengirimanView>> waiting() {
        return ApiResponse.ok(service.waiting());
    }

    @PostMapping("/create")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<PengirimanMutationView> create(@Valid @RequestBody CreatePengirimanPayload body) {
        PengirimanView created = alokasiService.create(
                body.jadwalId(),
                new AlokasiPayload(body.sekolahId(), body.jumlahPorsiDikirim()));
        return ApiResponse.created(service.getMutationView(created.id()));
    }

    @PutMapping("/update")
    public ApiResponse<PengirimanMutationView> update(@Valid @RequestBody UpdatePengirimanPayload body) {
        alokasiService.changeAmount(body.id(), body.jumlahPorsiDikirim());
        return ApiResponse.ok(service.getMutationView(body.id()));
    }

    @DeleteMapping("/{id}/batalkan")
    public ApiResponse<PengirimanMutationView> cancel(@PathVariable String id) {
        alokasiService.cancel(id, "Alokasi dibatalkan");
        return ApiResponse.ok(service.getMutationView(id));
    }

    @DeleteMapping("/{id}/draft")
    public ApiResponse<PengirimanView> removeDraftAllocation(@PathVariable String id) {
        return ApiResponse.ok(alokasiService.removeDraftAllocation(id));
    }

    @GetMapping("/{id}")
    public ApiResponse<PengirimanDetailView> get(@PathVariable String id) {
        return ApiResponse.ok(service.get(id));
    }

    @PutMapping("/berangkat")
    public ApiResponse<PengirimanMutationView> dispatch(@Valid @RequestBody DispatchPengirimanPayload body) {
        service.dispatch(body.id(), new KeberangkatanPayload(body.kurirId(), body.waktuBerangkat()));
        return ApiResponse.ok(service.getMutationView(body.id()));
    }

    @PutMapping("/gagal")
    public ApiResponse<PengirimanMutationView> fail(@Valid @RequestBody FailPengirimanPayload body) {
        service.fail(body.id(), body.alasan());
        return ApiResponse.ok(service.getMutationView(body.id()));
    }

    @PostMapping("/{id}/berangkat")
    public ApiResponse<PengirimanDetailView> dispatch(
            @PathVariable String id,
            @Valid @RequestBody KeberangkatanPayload body) {
        return ApiResponse.ok(service.dispatch(id, body));
    }

    @PostMapping("/{id}/gagal")
    public ApiResponse<PengirimanDetailView> fail(
            @PathVariable String id,
            @Valid @RequestBody AlasanPayload body) {
        return ApiResponse.ok(service.fail(id, body.alasan()));
    }
}