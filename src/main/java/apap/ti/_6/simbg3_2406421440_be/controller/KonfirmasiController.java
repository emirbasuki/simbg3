package apap.ti._6.simbg3_2406421440_be.controller;

import apap.ti._6.simbg3_2406421440_be.dto.*;

import apap.ti._6.simbg3_2406421440_be.service.PengirimanService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/konfirmasi")
public class KonfirmasiController {
    private final PengirimanService pengirimanService;

    public KonfirmasiController(PengirimanService pengirimanService) {
        this.pengirimanService = pengirimanService;
    }

    @PostMapping("/cek")
    public ApiResponse<RingkasanKonfirmasiView> check(@RequestBody CekKonfirmasiPayload payload) {
        if (payload == null) {
            throw new IllegalArgumentException("ID pengiriman atau kode konfirmasi tidak valid");
        }
        return ApiResponse.ok(pengirimanService.checkConfirmation(payload.id(), payload.kodeKonfirmasi()));
    }

    @PutMapping
    public ApiResponse<PengirimanDetailView> confirm(@Valid @RequestBody KonfirmasiPayload payload) {
        return ApiResponse.ok(pengirimanService.confirm(payload));
    }
}
