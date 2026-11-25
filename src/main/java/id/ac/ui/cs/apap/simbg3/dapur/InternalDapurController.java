package id.ac.ui.cs.apap.simbg3.dapur;

import id.ac.ui.cs.apap.simbg3.api.ApiException;
import id.ac.ui.cs.apap.simbg3.api.BaseResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.OffsetDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/internal/dapur")
public class InternalDapurController {
    private final DapurService service;
    public InternalDapurController(DapurService service) { this.service = service; }

    @GetMapping
    public BaseResponse<List<Dapur>> list(@RequestParam(required = false) OffsetDateTime updatedSince) {
        List<Dapur> data = service.findAll(false).stream()
                .filter(d -> updatedSince == null || d.getUpdatedAt().isAfter(updatedSince)).toList();
        return BaseResponse.of(200, "Daftar dapur berhasil diambil", data);
    }

    @GetMapping("/{id}")
    public BaseResponse<Dapur> detail(@PathVariable String id) {
        return BaseResponse.of(200, "Detail dapur berhasil diambil", service.findById(id));
    }
}
