package apap.ti._6.simbg3_2406421440_be.controller;

import apap.ti._6.simbg3_2406421440_be.dto.*;
import apap.ti._6.simbg3_2406421440_be.service.AlokasiService;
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
    public ApiResponse<List<PengirimanView>> all(@PathVariable String jadwalId) {
        return ApiResponse.ok(service.bySchedule(jadwalId));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<PengirimanView> create(@PathVariable String jadwalId, @Valid @RequestBody AlokasiPayload body) {
        return ApiResponse.created(service.create(jadwalId, body));
    }

    @PostMapping("/generate")
    public ApiResponse<GenerateAlokasiView> generate(@PathVariable String jadwalId) {
        return ApiResponse.ok(service.generate(jadwalId));
    }

    @PutMapping("/{pengirimanId}")
    public ApiResponse<PengirimanView> change(@PathVariable String pengirimanId, @Valid @RequestBody JumlahPorsiPayload body) {
        return ApiResponse.ok(service.changeAmount(pengirimanId, body.jumlahPorsiDikirim()));
    }

    @PostMapping("/{pengirimanId}/batalkan")
    public ApiResponse<PengirimanView> cancel(@PathVariable String pengirimanId, @Valid @RequestBody AlasanPayload body) {
        return ApiResponse.ok(service.cancel(pengirimanId, body.alasan()));
    }
}