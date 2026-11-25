package id.ac.ui.cs.apap.simbg3.controller;

import id.ac.ui.cs.apap.simbg3.dto.ApiResponse;
import id.ac.ui.cs.apap.simbg3.dto.HomeView;
import id.ac.ui.cs.apap.simbg3.security.RequireRoles;
import id.ac.ui.cs.apap.simbg3.service.HomeService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/home")
@RequireRoles({"ADMIN", "KOORDINATOR_BGN", "KEPALA_SPPG", "PETUGAS_SPPG", "OPERATOR_SEKOLAH"})
public class HomeController {
    private final HomeService service;
    public HomeController(HomeService service) { this.service = service; }
    @GetMapping public ApiResponse<HomeView> get() { return ApiResponse.ok(service.get()); }
}
