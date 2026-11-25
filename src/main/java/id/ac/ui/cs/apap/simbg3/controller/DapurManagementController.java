package id.ac.ui.cs.apap.simbg3.controller;

import id.ac.ui.cs.apap.simbg3.dto.ApiResponse;
import id.ac.ui.cs.apap.simbg3.dto.DapurPayload;
import id.ac.ui.cs.apap.simbg3.dto.DapurView;
import id.ac.ui.cs.apap.simbg3.dto.DapurUpdatePayload;
import id.ac.ui.cs.apap.simbg3.security.RequireRoles;
import id.ac.ui.cs.apap.simbg3.service.DapurManagementService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dapur")
@RequireRoles({"ADMIN", "KOORDINATOR_BGN", "KEPALA_SPPG", "PETUGAS_SPPG"})
public class DapurManagementController {
    private final DapurManagementService service;
    public DapurManagementController(DapurManagementService service) { this.service = service; }
    @PostMapping("/create") @RequireRoles({"ADMIN"}) @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<DapurView> create(@Valid @RequestBody DapurPayload body) { return ApiResponse.created(service.create(body)); }
    @PutMapping("/update") @RequireRoles({"ADMIN"})
    public ApiResponse<DapurView> update(@RequestBody @Valid DapurUpdatePayload body) { return ApiResponse.ok(service.update(body.id(), body.toPayload())); }
    @DeleteMapping("/{id}/nonaktifkan") @RequireRoles({"ADMIN"})
    public ApiResponse<DapurView> deactivate(@PathVariable String id) { return ApiResponse.ok(service.deactivate(id)); }
}
