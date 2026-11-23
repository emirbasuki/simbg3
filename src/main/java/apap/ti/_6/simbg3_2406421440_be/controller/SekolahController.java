package apap.ti._6.simbg3_2406421440_be.controller;

import apap.ti._6.simbg3_2406421440_be.dto.*;
import apap.ti._6.simbg3_2406421440_be.service.SekolahService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import java.util.*;
@RestController @RequestMapping("/api/sekolah")
public class SekolahController {
 private final SekolahService service;
 public SekolahController(SekolahService service){this.service=service;}
 @GetMapping public ApiResponse<List<SekolahView>> all(){return ApiResponse.ok(service.findAll());}
 @GetMapping("/{id}") public ApiResponse<SekolahDetailView> get(@PathVariable String id){return ApiResponse.ok(service.findById(id));}
 @PostMapping("/create") @org.springframework.web.bind.annotation.ResponseStatus(org.springframework.http.HttpStatus.CREATED)
 public ApiResponse<SekolahView> create(@Valid @RequestBody SekolahPayload body){return ApiResponse.created(service.create(body));}
 @PutMapping("/update") public ApiResponse<SekolahView> update(@Valid @RequestBody UpdateSekolahPayload body){
  SekolahPayload payload=new SekolahPayload(body.dapurId(),body.npsn(),body.namaSekolah(),body.jenjang(),body.alamat(),body.kebutuhanPorsiHarian(),body.namaKontak(),body.teleponKontak());
  return ApiResponse.ok(service.update(body.id(),payload));
 }
 @DeleteMapping("/{id}/nonaktifkan") public ApiResponse<SekolahView> deactivate(@PathVariable String id){return ApiResponse.ok(service.deactivate(id));}
}
