package id.ac.ui.cs.apap.simbg3.dapur;

import id.ac.ui.cs.apap.simbg3.api.BaseResponse;
import id.ac.ui.cs.apap.simbg3.security.ActorContext;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/dapur")
@Validated
public class DapurController {
    private final DapurService service;
    public DapurController(DapurService service) { this.service = service; }

    @GetMapping
    public BaseResponse<List<Dapur>> list(@RequestParam(defaultValue = "false") boolean aktif) {
        var actor = ActorContext.require();
        ActorContext.requireRole("ADMIN", "KOORDINATOR_BGN", "KEPALA_SPPG", "PETUGAS_SPPG");
        List<Dapur> data = service.findAll(aktif).stream()
                .filter(dapur -> "ADMIN".equals(actor.role()) || "KOORDINATOR_BGN".equals(actor.role())
                        || dapur.getId().equals(actor.dapurId()))
                .toList();
        return BaseResponse.of(200, "Daftar dapur berhasil diambil", data);
    }

    @GetMapping("/{id}")
    public BaseResponse<Dapur> detail(@PathVariable String id) {
        var actor = ActorContext.require();
        ActorContext.requireRole("ADMIN", "KOORDINATOR_BGN", "KEPALA_SPPG", "PETUGAS_SPPG");
        Dapur dapur = service.findById(id);
        if (!"ADMIN".equals(actor.role()) && !"KOORDINATOR_BGN".equals(actor.role())
                && !id.equals(actor.dapurId())) {
            throw new id.ac.ui.cs.apap.simbg3.api.ApiException(
                    org.springframework.http.HttpStatus.FORBIDDEN,
                    "Anda tidak memiliki akses ke resource ini.");
        }
        return BaseResponse.of(200, "Detail dapur berhasil diambil", dapur);
    }

    @PostMapping
    public ResponseEntity<BaseResponse<Dapur>> create(@Valid @RequestBody DapurRequest request) {
        ActorContext.requireRole("ADMIN");
        return ResponseEntity.status(HttpStatus.CREATED).body(
                BaseResponse.of(201, "Dapur berhasil ditambahkan", service.create(request)));
    }

    @PutMapping
    public BaseResponse<Dapur> update(@Valid @RequestBody DapurRequest request) {
        ActorContext.requireRole("ADMIN");
        return BaseResponse.of(200, "Dapur berhasil diperbarui", service.update(request));
    }

    @PutMapping("/{id}/nonaktif")
    public BaseResponse<Dapur> deactivate(@PathVariable String id) {
        ActorContext.requireRole("ADMIN");
        return BaseResponse.of(200, "Dapur berhasil dinonaktifkan", service.deactivate(id));
    }
}
