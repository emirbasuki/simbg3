package id.ac.ui.cs.apap.simbg3.controller;

import id.ac.ui.cs.apap.simbg3.api.ApiException;
import id.ac.ui.cs.apap.simbg3.api.BaseResponse;
import id.ac.ui.cs.apap.simbg3.client.Mbg2Client;
import id.ac.ui.cs.apap.simbg3.dto.ApiResponse;
import id.ac.ui.cs.apap.simbg3.dto.SekolahDetailView;
import id.ac.ui.cs.apap.simbg3.dto.SekolahView;
import id.ac.ui.cs.apap.simbg3.dto.UpdateSekolahPayload;
import id.ac.ui.cs.apap.simbg3.security.RequireRoles;
import id.ac.ui.cs.apap.simbg3.service.SchoolSyncService;
import id.ac.ui.cs.apap.simbg3.service.SekolahService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/sekolah")
public class SekolahController {
    private final SekolahService service;
    private final SchoolSyncService syncService;
    private final Mbg2Client mbg2Client;

    public SekolahController(SekolahService service, SchoolSyncService syncService, Mbg2Client mbg2Client) {
        this.service = service;
        this.syncService = syncService;
        this.mbg2Client = mbg2Client;
    }

    @GetMapping
    @RequireRoles({"ADMIN", "KOORDINATOR_BGN", "KEPALA_SPPG", "PETUGAS_SPPG", "OPERATOR_SEKOLAH"})
    public ApiResponse<List<SekolahView>> all(@RequestParam(required = false) String status,
            @RequestParam(required = false) String jenjang, @RequestParam(required = false) String dapurId,
            @RequestParam(required = false) String penugasan, @RequestParam(required = false) String q) {
        List<SekolahView> data = service.findAll().stream()
                .filter(s -> status == null || (s.status() != null && s.status().name().equalsIgnoreCase(status)))
                .filter(s -> jenjang == null || (s.jenjang() != null && s.jenjang().equalsIgnoreCase(jenjang)))
                .filter(s -> dapurId == null || (s.dapur() != null && dapurId.equals(s.dapur().id())))
                .filter(s -> penugasan == null || ("SUDAH_DITUGASKAN".equalsIgnoreCase(penugasan)
                        ? s.dapur() != null : "BELUM_DITUGASKAN".equalsIgnoreCase(penugasan) && s.dapur() == null))
                .filter(s -> q == null || q.isBlank() || contains(s.namaSekolah(), q) || contains(s.npsn(), q))
                .toList();
        return ApiResponse.ok(data);
    }

    @GetMapping("/{id}")
    @RequireRoles({"ADMIN", "KOORDINATOR_BGN", "KEPALA_SPPG", "PETUGAS_SPPG", "OPERATOR_SEKOLAH"})
    public ApiResponse<SekolahDetailView> get(@PathVariable String id) {
        service.findById(id); // Authorize the caller before contacting MBG2 for this school's recipient summary.
        Map<String, Object> recipients = null;
        boolean available = true;
        try { recipients = mbg2Client.getActiveRecipientSummary(id); }
        catch (ApiException unavailable) { available = false; }
        return ApiResponse.ok(service.findById(id, recipients, available));
    }

    @PutMapping("/update")
    @RequireRoles({"ADMIN", "KOORDINATOR_BGN", "KEPALA_SPPG"})
    public ApiResponse<SekolahView> update(@Valid @RequestBody UpdateSekolahPayload body) {
        return ApiResponse.ok(service.updateAssignment(body));
    }

    @PostMapping("/sinkron")
    @RequireRoles({"ADMIN"})
    public BaseResponse<Map<String, Object>> synchronize() {
        return BaseResponse.of(200, "Sinkronisasi sekolah berhasil", syncService.synchronize(true, true));
    }

    @GetMapping("/{id}/rekap-penerima")
    @RequireRoles({"ADMIN", "KOORDINATOR_BGN", "KEPALA_SPPG", "PETUGAS_SPPG"})
    public BaseResponse<Map<String, Object>> activeRecipients(@PathVariable String id) {
        service.requireSchool(id);
        return BaseResponse.of(200, "Rekap penerima aktif berhasil diambil",
                mbg2Client.getActiveRecipientSummary(id));
    }

    private boolean contains(String value, String term) {
        return value != null && value.toLowerCase(java.util.Locale.ROOT)
                .contains(term.toLowerCase(java.util.Locale.ROOT));
    }
}
