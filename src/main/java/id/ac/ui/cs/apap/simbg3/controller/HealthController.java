package id.ac.ui.cs.apap.simbg3.controller;

import id.ac.ui.cs.apap.simbg3.api.BaseResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.Map;

@RestController
public class HealthController {
    @GetMapping("/")
    public BaseResponse<Map<String, String>> health() {
        return BaseResponse.of(200, "SIMBG3 berjalan", Map.of("service", "simbg3", "status", "UP"));
    }
}
