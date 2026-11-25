package id.ac.ui.cs.apap.simbg3.dto;
import static org.junit.jupiter.api.Assertions.*;
import id.ac.ui.cs.apap.simbg3.model.*;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import id.ac.ui.cs.apap.simbg3.security.Actor;
import id.ac.ui.cs.apap.simbg3.security.ActorContext;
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

 @Test void mapsTerminalWasteDurationAndInactiveSchoolFlag(){
  Dapur kitchen=new Dapur();kitchen.setId("DPR1");kitchen.setNamaDapur("Dapur");kitchen.setStatus("AKTIF");
  JadwalDistribusi schedule=new JadwalDistribusi();schedule.setId("JDL1");schedule.setDapur(kitchen);schedule.setTanggalDistribusi(LocalDate.now());
  Sekolah school=new Sekolah();school.setId("SKL1");school.setNamaSekolah("Sekolah");school.setStatus(StatusSekolah.NONAKTIF);
  Pengiriman p=new Pengiriman();p.setId("PGR1");p.setJadwal(schedule);p.setSekolah(school);p.setStatus(StatusPengiriman.DITERIMA_SEBAGIAN);
  p.setJumlahPorsiDikirim(100);p.setJumlahPorsiDiterima(80);p.setKodeKonfirmasi("ABC123");
  p.setWaktuBerangkat(OffsetDateTime.parse("2026-11-25T08:00:00+07:00"));p.setWaktuDiterima(OffsetDateTime.parse("2026-11-25T10:15:00+07:00"));
  try {
   ActorContext.set(new Actor("op","op","Operator","OPERATOR_SEKOLAH",null,"SKL1"));
   var view=PengirimanDetailView.from(p,List.of());
   assertEquals(20,view.porsiTerbuang());assertEquals(135L,view.lamaPerjalananMenit());
   assertTrue(view.sekolahNonaktif());assertNull(view.kodeKonfirmasi());
   assertEquals(LocalDate.now(),PengirimanView.from(p).tanggalDistribusi());
  } finally { ActorContext.clear(); }
 }
}
