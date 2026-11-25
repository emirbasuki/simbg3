package id.ac.ui.cs.apap.simbg3.controller;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import id.ac.ui.cs.apap.simbg3.client.Mbg2Client;
import id.ac.ui.cs.apap.simbg3.dto.*;
import id.ac.ui.cs.apap.simbg3.model.StatusSekolah;
import id.ac.ui.cs.apap.simbg3.service.*;
import java.util.*;
import org.junit.jupiter.api.Test;
class SekolahControllerTest {
 SekolahService service=mock(SekolahService.class);SchoolSyncService sync=mock(SchoolSyncService.class);Mbg2Client mbg2=mock(Mbg2Client.class);
 SekolahController controller=new SekolahController(service,sync,mbg2);
 @Test void filtersSchoolsByQueryAssignmentAndStatus(){
  DapurView kitchen=new DapurView("DPR1","Dapur","Alamat","Wilayah",500,"PIC","0812","AKTIF",null);
  var assigned=new SekolahView("SKL1",kitchen,"123","Sekolah Satu","SD","Alamat",20,"PIC","0812",StatusSekolah.AKTIF,null,null,null,null,null);
  var free=new SekolahView("SKL2",null,"456","Sekolah Dua","SMP","Alamat",30,"PIC","0812",StatusSekolah.NONAKTIF,null,null,null,null,null);
  when(service.findAll()).thenReturn(List.of(assigned,free));
  assertEquals(1,controller.all("AKTIF","SD","DPR1","SUDAH_DITUGASKAN","satu").data().size());
  assertEquals("SKL2",controller.all(null,null,null,"BELUM_DITUGASKAN","dua").data().getFirst().id());
  assertTrue(controller.all("FINAL","SMA",null,"SUDAH_DITUGASKAN","missing").data().isEmpty());
 }
 @Test void detailSyncAndActiveRecipientEndpointsDelegate(){
  when(mbg2.getActiveRecipientSummary("SKL1")).thenReturn(Map.of("aktif",2));
  assertEquals(200,controller.get("SKL1").status());verify(service).findById("SKL1");
  controller.synchronize();verify(sync).synchronize(true,true);
  controller.activeRecipients("SKL1");verify(service).requireSchool("SKL1");
 }
}
