package id.ac.ui.cs.apap.simbg3.controller;

import id.ac.ui.cs.apap.simbg3.dto.*;
import id.ac.ui.cs.apap.simbg3.service.StatistikService;
import id.ac.ui.cs.apap.simbg3.security.RequireRoles;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/pengiriman/statistik")
@RequireRoles({"ADMIN", "KOORDINATOR_BGN", "KEPALA_SPPG"})
public class StatistikController {
 private final StatistikService service;public StatistikController(StatistikService s){service=s;}
 @GetMapping public ApiResponse<StatistikView> get(@RequestParam(name="period") String period,@RequestParam(name="year") int year){return ApiResponse.ok(service.get(period,year));}
}

