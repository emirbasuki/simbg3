package apap.ti._6.simbg3_2406421440_be.controller;

import apap.ti._6.simbg3_2406421440_be.dto.*;
import apap.ti._6.simbg3_2406421440_be.service.JadwalService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/jadwal")
public class JadwalController {
    private final JadwalService service;

    public JadwalController(JadwalService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<List<JadwalView>> all() {
        return ApiResponse.ok(service.all());
    }

    @GetMapping("/{id}")
    public ApiResponse<JadwalView> get(@PathVariable String id) {
        return ApiResponse.ok(service.get(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<JadwalView> create(@Valid @RequestBody JadwalPayload body) {
        return ApiResponse.created(service.create(body));
    }

    @PutMapping("/{id}")
    public ApiResponse<JadwalView> update(@PathVariable String id, @Valid @RequestBody TotalPorsiPayload body) {
        return ApiResponse.ok(service.update(id, body.totalPorsiTersedia()));
    }

    @PostMapping("/{id}/finalisasi")
    public ApiResponse<JadwalView> finalizeSchedule(@PathVariable String id) {
        return ApiResponse.ok(service.finalizeSchedule(id));
    }

    @PostMapping("/{id}/batalkan")
    public ApiResponse<JadwalView> cancel(@PathVariable String id, @Valid @RequestBody PembatalanPayload body) {
        return ApiResponse.ok(service.cancel(id, body.alasanPembatalan()));
    }
}