package id.ac.ui.cs.apap.simbg3.controller;

import id.ac.ui.cs.apap.simbg3.dto.*;
import id.ac.ui.cs.apap.simbg3.service.JadwalService;
import id.ac.ui.cs.apap.simbg3.service.DistributionReportService;
import id.ac.ui.cs.apap.simbg3.service.AlokasiService;
import id.ac.ui.cs.apap.simbg3.service.SchoolSyncService;
import id.ac.ui.cs.apap.simbg3.security.RequireRoles;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;

@RestController
@RequestMapping("/api/jadwal")
public class JadwalController {
    private final JadwalService service;
    private final DistributionReportService reportService;
    private final AlokasiService alokasiService;
    private final SchoolSyncService syncService;

    public JadwalController(JadwalService service, DistributionReportService reportService, AlokasiService alokasiService,
            SchoolSyncService syncService) {
        this.service = service;
        this.reportService = reportService;
        this.alokasiService = alokasiService;
        this.syncService = syncService;
    }

    @GetMapping
    @RequireRoles({"ADMIN", "KOORDINATOR_BGN", "KEPALA_SPPG", "PETUGAS_SPPG"})
    public ApiResponse<List<JadwalListItemView>> all(@RequestParam(required=false) String status,
            @RequestParam(required=false) String dapurId,
            @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate dari,
            @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate sampai,
            @RequestParam(required=false) String q) {
        return ApiResponse.ok(service.all(status,dapurId,dari,sampai,q));
    }

    @GetMapping("/{id}")
    @RequireRoles({"ADMIN", "KOORDINATOR_BGN", "KEPALA_SPPG", "PETUGAS_SPPG"})
    public ApiResponse<JadwalDetailView> get(@PathVariable String id) {
        return ApiResponse.ok(service.detail(id));
    }

    @PostMapping("/create")
    @RequireRoles({"PETUGAS_SPPG"})
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<JadwalView> create(@Valid @RequestBody JadwalPayload body) {
        return ApiResponse.created(service.create(body));
    }

    @PutMapping("/update")
    @RequireRoles({"PETUGAS_SPPG"})
    public ApiResponse<JadwalView> update(@Valid @RequestBody UpdateJadwalPayload body) {
        return ApiResponse.ok(service.update(body.id(), body.totalPorsiTersedia()));
    }

    @PutMapping("/{id}/finalisasi")
    @RequireRoles({"KEPALA_SPPG"})
    public ApiResponse<JadwalView> finalizeSchedule(@PathVariable String id) {
        // MBG2 tidak mengirim notifikasi perubahan status sekolah, jadi replika disegarkan dulu supaya
        // sekolah yang baru dinonaktifkan tidak ikut dihitung sebagai syarat finalisasi.
        syncService.synchronize(true, false);
        return ApiResponse.ok(service.finalizeSchedule(id));
    }

    @PutMapping("/batalkan")
    @RequireRoles({"KEPALA_SPPG"})
    public ApiResponse<JadwalView> cancel(@Valid @RequestBody CancelSchedulePayload body) {
        return ApiResponse.ok(service.cancel(body.id(), body.alasanPembatalan()));
    }

    @PostMapping("/{id}/salin")
    @RequireRoles({"PETUGAS_SPPG"})
    @org.springframework.web.bind.annotation.ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ScheduleCopyView> copy(@PathVariable String id,
            @Valid @RequestBody CopySchedulePayload body) {
        return ApiResponse.created(service.copySchedule(id, body.tanggalDistribusi()));
    }

    @GetMapping("/{id}/berita-acara")
    @RequireRoles({"ADMIN", "KOORDINATOR_BGN", "KEPALA_SPPG"})
    public ApiResponse<BeritaAcaraView> beritaAcara(@PathVariable String id) {
        return ApiResponse.ok(reportService.beritaAcara(id));
    }

    @PostMapping("/{id}/generate-alokasi")
    @RequireRoles({"PETUGAS_SPPG"})
    public ApiResponse<GenerateAlokasiView> generate(@PathVariable String id) {
        GenerateAlokasiView result = alokasiService.generate(id);
        return result.pengiriman().isEmpty()
                ? ApiResponse.of(200, "Tidak ada sekolah yang perlu dialokasikan", result)
                : ApiResponse.ok(result);
    }
}
