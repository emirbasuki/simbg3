package apap.ti._6.simbg3_2406421440_be.controller;

import apap.ti._6.simbg3_2406421440_be.dto.ApiResponse;
import apap.ti._6.simbg3_2406421440_be.dto.DapurView;
import apap.ti._6.simbg3_2406421440_be.dto.KurirView;
import apap.ti._6.simbg3_2406421440_be.service.ReferenceService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;

@RestController
@RequestMapping("/api")
public class ReferenceController {
    private final ReferenceService referenceService;

    public ReferenceController(ReferenceService referenceService) {
        this.referenceService = referenceService;
    }

    @GetMapping("/dapur")
    public ApiResponse<List<DapurView>> kitchens() {
        return ApiResponse.ok(referenceService.kitchens());
    }

    @GetMapping("/kurir")
    public ApiResponse<List<KurirView>> couriers() {
        return ApiResponse.ok(referenceService.couriers());
    }
}