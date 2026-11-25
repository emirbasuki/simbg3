package id.ac.ui.cs.apap.simbg3.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import id.ac.ui.cs.apap.simbg3.api.ApiException;
import id.ac.ui.cs.apap.simbg3.dto.InternalRealizationView;
import id.ac.ui.cs.apap.simbg3.model.*;
import id.ac.ui.cs.apap.simbg3.repository.*;
import id.ac.ui.cs.apap.simbg3.service.*;
import java.time.OffsetDateTime;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class InternalMbg3ControllerTest {
    DapurRepository dapurs=mock(DapurRepository.class); SekolahRepository schools=mock(SekolahRepository.class);
    PengirimanRepository shipments=mock(PengirimanRepository.class); SchoolSyncService sync=mock(SchoolSyncService.class);
    InternalRealizationService realization=mock(InternalRealizationService.class);
    InternalMbg3Controller controller=new InternalMbg3Controller(dapurs,schools,shipments,sync,realization);

    @Test void dapurEndpointsFilterSortAndNotFound() {
        Dapur a=kitchen("DPR0002"), b=kitchen("DPR0001");
        when(dapurs.findAll()).thenReturn(List.of(a,b));
        assertEquals("DPR0001",controller.kitchens(null).data().getFirst().id());
        when(dapurs.findById("DPR0001")).thenReturn(Optional.of(b));
        assertEquals("DPR0001",controller.kitchen("DPR0001").data().id());
        when(dapurs.findById("missing")).thenReturn(Optional.empty());
        assertEquals(HttpStatus.NOT_FOUND,assertThrows(ApiException.class,()->controller.kitchen("missing")).status());
    }

    @Test void mappingFiltersUnassignedAndSupportsBothFilters() {
        Sekolah assigned=school("SKL0001",kitchen("DPR0001")); Sekolah unassigned=school("SKL0002",null);
        when(schools.findAll()).thenReturn(List.of(unassigned,assigned));
        assertEquals(1,controller.mapping(null,null).data().size());
        assertEquals("SKL0001",controller.mapping("DPR0001","SKL0001").data().getFirst().sekolahId());
        assertTrue(controller.mapping("DPR0002",null).data().isEmpty());
    }

    @Test void shipmentEndpointsActiveCountAndRealizationDelegate() {
        Pengiriman active=shipment("PGR0001",StatusPengiriman.DALAM_PERJALANAN);
        Pengiriman scheduled=shipment("PGR0002",StatusPengiriman.DIJADWALKAN);
        Pengiriman finished=shipment("PGR0003",StatusPengiriman.DITERIMA);
        when(shipments.findBySekolah_IdOrderByJadwal_TanggalDistribusiDesc("SKL0001")).thenReturn(List.of(active,scheduled,finished));
        assertEquals(3,controller.shipments("SKL0001").data().size());
        var summary=controller.activeShipments("SKL0001").data();
        assertEquals(2L,summary.get("jumlahAktif")); assertEquals(true,summary.get("adaDijadwalkan"));
        assertEquals(true,summary.get("adaDalamPerjalanan"));
        InternalRealizationView expected=new InternalRealizationView("SEKOLAH",null,null,0,0,0,0,List.of());
        when(realization.calculate("SEKOLAH",null,null,null,null)).thenReturn(expected);
        assertSame(expected,controller.realization("SEKOLAH",null,null,null,null).data());
    }

    @Test void syncAndShipmentDetail() {
        Map<String,Object> payload=Map.of("id","SKL0001");
        assertEquals(200,controller.syncSchool(payload).status()); verify(sync).synchronizeOne(payload);
        Pengiriman shipment=shipment("PGR0001",StatusPengiriman.DITERIMA);
        when(shipments.findById("PGR0001")).thenReturn(Optional.of(shipment));
        assertEquals("PGR0001",controller.shipment("PGR0001").data().id());
        Pengiriman rejected=shipment("PGR0002",StatusPengiriman.DITOLAK);
        rejected.setJumlahPorsiDiterima(5);
        when(shipments.findById("PGR0002")).thenReturn(Optional.of(rejected));
        var rejectedView=controller.shipment("PGR0002").data();
        assertEquals(0,rejectedView.jumlahPorsiDiterima());
        assertEquals(20,rejectedView.porsiTerbuang());
        when(shipments.findById("missing")).thenReturn(Optional.empty());
        assertEquals(HttpStatus.NOT_FOUND,assertThrows(ApiException.class,()->controller.shipment("missing")).status());
    }

    private Dapur kitchen(String id){Dapur d=new Dapur();d.setId(id);d.setNamaDapur(id);d.setStatus("AKTIF");d.setKapasitasProduksiHarian(500);d.setUpdatedAt(OffsetDateTime.now());return d;}
    private Sekolah school(String id,Dapur d){Sekolah s=new Sekolah();s.setId(id);s.setNamaSekolah(id);s.setStatus(StatusSekolah.AKTIF);s.setDapur(d);return s;}
    private Pengiriman shipment(String id,StatusPengiriman status){Pengiriman p=new Pengiriman();p.setId(id);p.setStatus(status);p.setDapurId("DPR0001");p.setNamaDapur("Dapur");p.setJumlahPorsiDikirim(20);p.setKebutuhanPorsi(20);JadwalDistribusi j=new JadwalDistribusi();j.setId("JDL0001");j.setTanggalDistribusi(java.time.LocalDate.now());p.setJadwal(j);p.setSekolah(school("SKL0001",null));return p;}
}
