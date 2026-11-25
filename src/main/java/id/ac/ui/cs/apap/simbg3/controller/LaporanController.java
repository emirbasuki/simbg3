package id.ac.ui.cs.apap.simbg3.controller;

import id.ac.ui.cs.apap.simbg3.dto.ApiResponse;
import id.ac.ui.cs.apap.simbg3.dto.RealizationReportView;
import id.ac.ui.cs.apap.simbg3.security.RequireRoles;
import id.ac.ui.cs.apap.simbg3.service.DistributionReportService;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/laporan")
@RequireRoles({"ADMIN", "KOORDINATOR_BGN", "KEPALA_SPPG"})
public class LaporanController {
    private final DistributionReportService service;
    public LaporanController(DistributionReportService service) { this.service = service; }

    @GetMapping("/realisasi")
    public ApiResponse<RealizationReportView> realisasi(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dari,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate sampai,
            @RequestParam(required = false) String dapurId,
            @RequestParam(required = false) String sekolahId) {
        return ApiResponse.ok(service.realisasi(dari, sampai, dapurId, sekolahId));
    }
}
