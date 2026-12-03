package id.ac.ui.cs.apap.simbg3.controller;

import id.ac.ui.cs.apap.simbg3.dto.ApiResponse;
import id.ac.ui.cs.apap.simbg3.dto.AuditTrailPageView;
import id.ac.ui.cs.apap.simbg3.security.RequireRoles;
import id.ac.ui.cs.apap.simbg3.service.AuditTrailService;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/riwayat")
@RequireRoles({"ADMIN", "KOORDINATOR_BGN", "KEPALA_SPPG"})
public class RiwayatController {
    private final AuditTrailService service;
    public RiwayatController(AuditTrailService service) { this.service = service; }

    @GetMapping
    public ApiResponse<AuditTrailPageView> search(
            @RequestParam(required = false) String pengirimanId,
            @RequestParam(required = false) String statusBaru,
            @RequestParam(required = false) String diubahOleh,
            @RequestParam(required = false) String dilakukanOleh,
            @RequestParam(required = false) String sumber,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dari,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate sampai,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(service.search(pengirimanId, statusBaru, dilakukanOleh != null ? dilakukanOleh : diubahOleh, sumber, dari, sampai, page, size));
    }
}
