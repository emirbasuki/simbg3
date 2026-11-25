package id.ac.ui.cs.apap.simbg3.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import id.ac.ui.cs.apap.simbg3.dto.*;
import id.ac.ui.cs.apap.simbg3.service.*;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class ControllerDelegationTest {
    @Test void simpleReadControllersDelegateAndWrapResponses() {
        HomeService home=mock(HomeService.class); assertEquals(200,new HomeController(home).get().status()); verify(home).get();
        assertEquals("simbg3",new HealthController().health().data().get("service"));
        ReferenceService refs=mock(ReferenceService.class); ReferenceController reference=new ReferenceController(refs);
        reference.kitchens(); reference.kitchen("DPR0001"); reference.couriers();
        verify(refs).kitchens();verify(refs).kitchen("DPR0001");verify(refs).couriers();
        StatistikService stats=mock(StatistikService.class); new StatistikController(stats).get("BULAN",2026); verify(stats).get("BULAN",2026);
        AuditTrailService audit=mock(AuditTrailService.class); new RiwayatController(audit).search(null,null,null,null,null,null,0,20); verify(audit).search(null,null,null,null,null,null,0,20);
        DistributionReportService reports=mock(DistributionReportService.class);
        new LaporanController(reports).realisasi(LocalDate.now(),LocalDate.now(),null,null);verify(reports).realisasi(any(),any(),isNull(),isNull());
    }

    @Test void jadwalReadAndActionEndpointsDelegate() {
        JadwalService schedules=mock(JadwalService.class); DistributionReportService reports=mock(DistributionReportService.class); AlokasiService allocations=mock(AlokasiService.class);
        when(allocations.generate("JDL0001")).thenReturn(new GenerateAlokasiView(List.of(),0));
        JadwalController controller=new JadwalController(schedules,reports,allocations);
        controller.all(null,null,null,null,null);controller.get("JDL0001");controller.finalizeSchedule("JDL0001");
        assertEquals("Tidak ada sekolah yang perlu dialokasikan",controller.generate("JDL0001").message());controller.beritaAcara("JDL0001");
        verify(schedules).all(null,null,null,null,null);verify(schedules).detail("JDL0001");verify(schedules).finalizeSchedule("JDL0001");
        verify(allocations).generate("JDL0001");verify(reports).beritaAcara("JDL0001");
    }

    @Test void alokasiAndPengirimanReadEndpointsDelegateAndFilter() {
        AlokasiService allocations=mock(AlokasiService.class); PengirimanService shipments=mock(PengirimanService.class);
        when(allocations.generate("JDL0001")).thenReturn(new GenerateAlokasiView(List.of(),0));
        AlokasiController allocationController=new AlokasiController(allocations);
        allocationController.all("JDL0001");assertEquals("Tidak ada sekolah yang perlu dialokasikan",allocationController.generate("JDL0001").message());verify(allocations).bySchedule("JDL0001");verify(allocations).generate("JDL0001");
        PengirimanController controller=new PengirimanController(shipments,allocations);
        when(shipments.all()).thenReturn(List.of());controller.all(null,null,null);controller.all("DITERIMA","DPR0001","x");controller.waiting();controller.get("PGR0001");
        verify(shipments,times(2)).all();verify(shipments).waiting();verify(shipments).get("PGR0001");
    }

    @Test void konfirmasiControllerRejectsNullAndDelegatesLookup() {
        PengirimanService shipments=mock(PengirimanService.class);KonfirmasiController controller=new KonfirmasiController(shipments);
        assertThrows(IllegalArgumentException.class,()->controller.check(null));
        controller.check(new CekKonfirmasiPayload("PGR0001","123456"));verify(shipments).checkConfirmation("PGR0001","123456");
    }
}
