package id.ac.ui.cs.apap.simbg3.controller;

import id.ac.ui.cs.apap.simbg3.dto.ApiResponse;
import id.ac.ui.cs.apap.simbg3.dto.DapurView;
import id.ac.ui.cs.apap.simbg3.dto.KurirView;
import id.ac.ui.cs.apap.simbg3.service.ReferenceService;
import id.ac.ui.cs.apap.simbg3.security.RequireRoles;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;

@RestController
@RequestMapping("/api")
@RequireRoles({"ADMIN", "KOORDINATOR_BGN", "KEPALA_SPPG", "PETUGAS_SPPG"})
public class ReferenceController {
    private final ReferenceService referenceService;

    public ReferenceController(ReferenceService referenceService) {
        this.referenceService = referenceService;
    }

    @GetMapping("/dapur")
    public ApiResponse<List<DapurView>> kitchens() {
        return ApiResponse.ok(referenceService.kitchens());
    }

    @GetMapping("/dapur/{id}")
    public ApiResponse<DapurView> kitchen(@org.springframework.web.bind.annotation.PathVariable String id) {
        return ApiResponse.ok(referenceService.kitchen(id));
    }

    @GetMapping("/kurir")
    public ApiResponse<List<KurirView>> couriers() {
        return ApiResponse.ok(referenceService.couriers());
    }
}
