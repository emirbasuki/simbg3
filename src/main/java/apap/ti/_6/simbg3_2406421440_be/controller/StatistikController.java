package apap.ti._6.simbg3_2406421440_be.controller;

import apap.ti._6.simbg3_2406421440_be.dto.*;
import apap.ti._6.simbg3_2406421440_be.service.StatistikService;
import org.springframework.web.bind.annotation.*;
import java.time.Year;
@RestController @RequestMapping("/api/pengiriman/statistik")
public class StatistikController {
 private final StatistikService service;public StatistikController(StatistikService s){service=s;}
 @GetMapping public ApiResponse<StatistikView> get(
  @RequestParam(name="period", defaultValue="BULANAN") String period,
  @RequestParam(name="year", required=false) Integer year
 ){
  return ApiResponse.ok(service.get(period,year==null?Year.now().getValue():year));
 }
}
