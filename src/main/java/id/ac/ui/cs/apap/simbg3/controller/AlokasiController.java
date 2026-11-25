package id.ac.ui.cs.apap.simbg3.controller;

import id.ac.ui.cs.apap.simbg3.dto.*;
import id.ac.ui.cs.apap.simbg3.service.AlokasiService;
import id.ac.ui.cs.apap.simbg3.security.RequireRoles;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/jadwal/{jadwalId}/pengiriman")
public class AlokasiController {
    private final AlokasiService service;

    public AlokasiController(AlokasiService service) {
        this.service = service;
    }

    @GetMapping
    @RequireRoles({"ADMIN", "KOORDINATOR_BGN", "KEPALA_SPPG", "PETUGAS_SPPG"})
    public ApiResponse<List<PengirimanView>> all(@PathVariable String jadwalId) {
        return ApiResponse.ok(service.bySchedule(jadwalId));
    }

    @PostMapping
    @RequireRoles({"PETUGAS_SPPG"})
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<PengirimanView> create(@PathVariable String jadwalId, @Valid @RequestBody AlokasiPayload body) {
        return ApiResponse.created(service.create(jadwalId, body));
    }

    @PostMapping("/generate")
    @RequireRoles({"PETUGAS_SPPG"})
    public ApiResponse<GenerateAlokasiView> generate(@PathVariable String jadwalId) {
        GenerateAlokasiView result = service.generate(jadwalId);
        return result.pengiriman().isEmpty()
                ? ApiResponse.of(200, "Tidak ada sekolah yang perlu dialokasikan", result)
                : ApiResponse.ok(result);
    }

    @PutMapping("/{pengirimanId}")
    @RequireRoles({"PETUGAS_SPPG"})
    public ApiResponse<PengirimanView> change(@PathVariable String pengirimanId, @Valid @RequestBody JumlahPorsiPayload body) {
        return ApiResponse.ok(service.changeAmount(pengirimanId, body.jumlahPorsiDikirim()));
    }

    @PostMapping("/{pengirimanId}/batalkan")
    @RequireRoles({"PETUGAS_SPPG"})
    public ApiResponse<PengirimanView> cancel(@PathVariable String pengirimanId, @Valid @RequestBody AlasanPayload body) {
        return ApiResponse.ok(service.cancel(pengirimanId, body.alasan()));
    }
}
