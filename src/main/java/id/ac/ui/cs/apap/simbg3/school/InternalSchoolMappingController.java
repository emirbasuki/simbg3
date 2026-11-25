package id.ac.ui.cs.apap.simbg3.school;

import id.ac.ui.cs.apap.simbg3.api.BaseResponse;
import id.ac.ui.cs.apap.simbg3.dapur.DapurRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/internal/pemetaan-sekolah")
public class InternalSchoolMappingController {
    private final SekolahRepository schools;
    private final DapurRepository kitchens;

    public InternalSchoolMappingController(SekolahRepository schools, DapurRepository kitchens) {
        this.schools = schools;
        this.kitchens = kitchens;
    }

    @GetMapping
    public BaseResponse<List<Map<String, Object>>> list(@RequestParam(required = false) String dapurId,
            @RequestParam(required = false) String sekolahId) {
        List<Map<String, Object>> result = schools.findAll().stream()
                .filter(school -> school.getDapurId() != null)
                .filter(school -> dapurId == null || dapurId.equals(school.getDapurId()))
                .filter(school -> sekolahId == null || sekolahId.equals(school.getId()))
                .map(school -> {
                    var kitchen = kitchens.findById(school.getDapurId()).orElse(null);
                    return Map.<String, Object>of(
                            "sekolahId", school.getId(),
                            "namaSekolah", school.getNamaSekolah(),
                            "dapurId", school.getDapurId(),
                            "namaDapur", kitchen == null ? "-" : kitchen.getNamaDapur(),
                            "statusSekolah", school.getStatus());
                }).toList();
        return BaseResponse.of(200, "Pemetaan sekolah ke dapur berhasil diambil", result);
    }
}
