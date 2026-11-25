package id.ac.ui.cs.apap.simbg3.controller;

import id.ac.ui.cs.apap.simbg3.dto.*;

import id.ac.ui.cs.apap.simbg3.service.PengirimanService;
import id.ac.ui.cs.apap.simbg3.security.RequireRoles;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/konfirmasi")
@RequireRoles({"OPERATOR_SEKOLAH"})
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

