package id.ac.ui.cs.apap.simbg3.dto;
import static org.junit.jupiter.api.Assertions.*;
import id.ac.ui.cs.apap.simbg3.model.*;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
class AdditionalDtoMappingTest {
 @Test void mapsShipmentHistoryAndMutation(){
  JadwalDistribusi schedule=new JadwalDistribusi();schedule.setId("JDL1");schedule.setTanggalDistribusi(LocalDate.now());
  Sekolah school=new Sekolah();school.setId("SKL1");
  Pengiriman p=new Pengiriman();p.setId("PGR1");p.setJadwal(schedule);p.setSekolah(school);p.setStatus(StatusPengiriman.DITERIMA);p.setJumlahPorsiDikirim(20);
  RiwayatStatusPengiriman history=new RiwayatStatusPengiriman();history.setId("RSP1");history.setStatusBaru(StatusPengiriman.DITERIMA);
  assertEquals("PGR1",SekolahRiwayatPengirimanView.from(p).pengirimanId());
  assertEquals("JDL1",PengirimanMutationView.from(p,List.of(history)).jadwalId());
  assertEquals("RSP1",RiwayatView.from(history).id());
 }
}
