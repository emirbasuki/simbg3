package id.ac.ui.cs.apap.simbg3.controller;

import id.ac.ui.cs.apap.simbg3.api.ApiException;
import id.ac.ui.cs.apap.simbg3.dto.ApiResponse;
import id.ac.ui.cs.apap.simbg3.dto.DapurView;
import id.ac.ui.cs.apap.simbg3.dto.InternalMappingView;
import id.ac.ui.cs.apap.simbg3.dto.InternalPengirimanView;
import id.ac.ui.cs.apap.simbg3.model.*;
import id.ac.ui.cs.apap.simbg3.repository.DapurRepository;
import id.ac.ui.cs.apap.simbg3.repository.PengirimanRepository;
import id.ac.ui.cs.apap.simbg3.repository.SekolahRepository;
import id.ac.ui.cs.apap.simbg3.service.SchoolSyncService;
import id.ac.ui.cs.apap.simbg3.service.InternalRealizationService;
import id.ac.ui.cs.apap.simbg3.dto.InternalRealizationView;
import java.time.LocalDate;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.OffsetDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/internal")
public class InternalMbg3Controller {
    private final DapurRepository dapurRepository;
    private final SekolahRepository sekolahRepository;
    private final PengirimanRepository pengirimanRepository;
    private final SchoolSyncService schoolSyncService;
    private final InternalRealizationService realizationService;

    public InternalMbg3Controller(DapurRepository dapurRepository, SekolahRepository sekolahRepository,
                                  PengirimanRepository pengirimanRepository, SchoolSyncService schoolSyncService,
                                  InternalRealizationService realizationService) {
        this.dapurRepository = dapurRepository;
        this.sekolahRepository = sekolahRepository;
        this.pengirimanRepository = pengirimanRepository;
        this.schoolSyncService = schoolSyncService;
        this.realizationService = realizationService;
    }

    @GetMapping("/dapur")
    public ApiResponse<List<DapurView>> kitchens(@RequestParam(required = false) OffsetDateTime updatedSince) {
        List<DapurView> data = dapurRepository.findAll().stream()
                .filter(d -> updatedSince == null || d.getUpdatedAt().isAfter(updatedSince))
                .sorted(java.util.Comparator.comparing(Dapur::getId))
                .map(DapurView::from).toList();
        return ApiResponse.ok(data);
    }

    @GetMapping("/dapur/{id}")
    public ApiResponse<DapurView> kitchen(@PathVariable String id) {
        Dapur kitchen = dapurRepository.findById(id).orElseThrow(() ->
                new ApiException(HttpStatus.NOT_FOUND, "Dapur tidak ditemukan"));
        return ApiResponse.ok(DapurView.from(kitchen));
    }

    @GetMapping("/pemetaan-sekolah")
    @Transactional(readOnly = true)
    public ApiResponse<List<InternalMappingView>> mapping(@RequestParam(required = false) String dapurId,
                                                           @RequestParam(required = false) String sekolahId) {
        List<InternalMappingView> data = sekolahRepository.findAll().stream()
                .filter(s -> s.getDapur() != null)
                .filter(s -> dapurId == null || dapurId.equals(s.getDapur().getId()))
                .filter(s -> sekolahId == null || sekolahId.equals(s.getId()))
                .sorted(java.util.Comparator.comparing(Sekolah::getId))
                .map(s -> new InternalMappingView(s.getId(), s.getNamaSekolah(), s.getDapur().getId(),
                        s.getDapur().getNamaDapur(), s.getStatus().name())).toList();
        return ApiResponse.ok(data);
    }

    @GetMapping("/pengiriman")
    @Transactional(readOnly = true)
    public ApiResponse<List<InternalPengirimanView>> shipments(@RequestParam String sekolahId) {
        List<InternalPengirimanView> data = pengirimanRepository.findBySekolah_IdOrderByJadwal_TanggalDistribusiDesc(sekolahId)
                .stream().map(InternalPengirimanView::from).toList();
        return ApiResponse.ok(data);
    }

    @GetMapping("/pengiriman/{id}")
    @Transactional(readOnly = true)
    public ApiResponse<InternalPengirimanView> shipment(@PathVariable String id) {
        Pengiriman shipment = pengirimanRepository.findById(id).orElseThrow(() ->
                new ApiException(HttpStatus.NOT_FOUND, "Pengiriman tidak ditemukan"));
        return ApiResponse.ok(InternalPengirimanView.from(shipment));
    }

    @PostMapping("/sync/sekolah")
    public ApiResponse<Void> syncSchool(@RequestBody java.util.Map<String,Object> body) {
        schoolSyncService.synchronizeOne(body);
        return ApiResponse.ok(null);
    }

    @GetMapping("/sekolah/{sekolahId}/pengiriman-aktif")
    public ApiResponse<java.util.Map<String,Object>> activeShipments(@PathVariable String sekolahId) {
        var rows=pengirimanRepository.findBySekolah_IdOrderByJadwal_TanggalDistribusiDesc(sekolahId);
        long active=rows.stream()
                .filter(row->row.getStatus()==StatusPengiriman.DIJADWALKAN||row.getStatus()==StatusPengiriman.DALAM_PERJALANAN).count();
        boolean scheduled=rows.stream()
                .anyMatch(row->row.getStatus()==StatusPengiriman.DIJADWALKAN);
        boolean travelling=rows.stream()
                .anyMatch(row->row.getStatus()==StatusPengiriman.DALAM_PERJALANAN);
        return ApiResponse.ok(java.util.Map.of("jumlahAktif",active,"adaDijadwalkan",scheduled,"adaDalamPerjalanan",travelling));
    }

    @GetMapping("/realisasi-porsi")
    public ApiResponse<InternalRealizationView> realization(
            @RequestParam(defaultValue="SEKOLAH") String groupBy,
            @RequestParam(required=false) LocalDate dari,
            @RequestParam(required=false) LocalDate sampai,
            @RequestParam(required=false) String dapurId,
            @RequestParam(required=false) String sekolahId) {
        return ApiResponse.ok(realizationService.calculate(groupBy,dari,sampai,dapurId,sekolahId));
    }
}
