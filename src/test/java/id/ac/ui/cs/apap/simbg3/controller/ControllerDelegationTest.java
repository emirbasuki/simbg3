package id.ac.ui.cs.apap.simbg3.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import id.ac.ui.cs.apap.simbg3.dto.*;
import id.ac.ui.cs.apap.simbg3.service.*;
import id.ac.ui.cs.apap.simbg3.client.Mbg2Client;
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

    @Test void scheduleMutationRoutesDelegateEveryPayloadField() {
        JadwalService schedules=mock(JadwalService.class);
        DistributionReportService reports=mock(DistributionReportService.class);
        AlokasiService allocations=mock(AlokasiService.class);
        JadwalController controller=new JadwalController(schedules,reports,allocations);
        LocalDate date=LocalDate.now().plusDays(1);
        controller.create(new JadwalPayload("DPR0001",date,300));
        controller.update(new UpdateJadwalPayload("JDL0001",250));
        controller.cancel(new CancelSchedulePayload("JDL0001","alasan"));
        controller.copy("JDL0001",new CopySchedulePayload(date));
        verify(schedules).create(new JadwalPayload("DPR0001",date,300));
        verify(schedules).update("JDL0001",250);
        verify(schedules).cancel("JDL0001","alasan");
        verify(schedules).copySchedule("JDL0001",date);
    }

    @Test void allocationAndShipmentMutationRoutesDelegate() {
        AlokasiService allocations=mock(AlokasiService.class);
        PengirimanService shipments=mock(PengirimanService.class);
        AlokasiController allocationController=new AlokasiController(allocations);
        allocationController.create("JDL0001",new AlokasiPayload("SKL0001",100));
        allocationController.change("PGR0001",new JumlahPorsiPayload(90));
        allocationController.cancel("PGR0001",new AlasanPayload("alasan"));
        verify(allocations).create("JDL0001",new AlokasiPayload("SKL0001",100));
        verify(allocations).changeAmount("PGR0001",90);
        verify(allocations).cancel("PGR0001","alasan");

        PengirimanController controller=new PengirimanController(shipments,allocations);
        PengirimanView created=mock(PengirimanView.class);
        when(allocations.create("JDL0001",new AlokasiPayload("SKL0001",100))).thenReturn(created);
        when(created.id()).thenReturn("PGR0001");
        var departure=new KeberangkatanPayload("KR0001",java.time.OffsetDateTime.now());
        controller.create(new CreatePengirimanPayload("JDL0001","SKL0001",100));
        controller.update(new UpdatePengirimanPayload("PGR0001",90));
        controller.cancel("PGR0001");
        controller.removeDraftAllocation("PGR0001");
        controller.dispatch(new DispatchPengirimanPayload("PGR0001","KR0001",departure.waktuBerangkat()));
        controller.fail(new FailPengirimanPayload("PGR0001","kendala"));
        controller.dispatch("PGR0001",departure);
        controller.fail("PGR0001",new AlasanPayload("kendala"));
        verify(shipments,times(5)).getMutationView("PGR0001");
        verify(shipments,times(2)).dispatch("PGR0001",departure);
    }

    @Test void kitchenMutationRoutesDelegateAndMapUpdatePayload() {
        DapurManagementService kitchens=mock(DapurManagementService.class);
        DapurManagementController controller=new DapurManagementController(kitchens);
        DapurPayload create=new DapurPayload("Dapur A","alamat","wilayah",500,"PIC","0812");
        DapurUpdatePayload update=new DapurUpdatePayload("DPR0001","Dapur B","alamat","wilayah",600,"PIC B","0813");
        controller.create(create);controller.update(update);controller.deactivate("DPR0001");
        verify(kitchens).create(create);
        verify(kitchens).update("DPR0001",update.toPayload());
        verify(kitchens).deactivate("DPR0001");
    }

    @Test void nonemptyGenerationUsesSuccessEnvelopeAndShipmentSearchIsCaseInsensitive() {
        AlokasiService allocations=mock(AlokasiService.class);
        PengirimanService shipments=mock(PengirimanService.class);
        PengirimanView shipment=mock(PengirimanView.class);
        SekolahView school=mock(SekolahView.class);
        when(shipment.id()).thenReturn("PGR0001");
        when(shipment.status()).thenReturn(id.ac.ui.cs.apap.simbg3.model.StatusPengiriman.DIJADWALKAN);
        when(shipment.dapurId()).thenReturn("DPR0001");
        when(shipment.sekolah()).thenReturn(school);
        when(school.namaSekolah()).thenReturn("SD Merdeka");
        when(school.npsn()).thenReturn("12345678");
        when(shipments.all()).thenReturn(List.of(shipment));
        when(allocations.generate("JDL0001")).thenReturn(new GenerateAlokasiView(List.of(shipment),100));

        var generated=new JadwalController(mock(JadwalService.class),mock(DistributionReportService.class),allocations)
                .generate("JDL0001");
        assertEquals("Success",generated.message());
        assertEquals(200,new AlokasiController(allocations).generate("JDL0001").status());
        var found=new PengirimanController(shipments,allocations).all("DIJADWALKAN","DPR0001","MERDEKA");
        assertEquals(1,found.data().size());
        assertTrue(new PengirimanController(shipments,allocations).all(null,null,"not-found").data().isEmpty());
    }

    @Test void schoolAndConfirmationRoutesDelegateToServicesAndMasterClient() {
        SekolahService schools=mock(SekolahService.class);
        SchoolSyncService sync=mock(SchoolSyncService.class);
        Mbg2Client mbg2=mock(Mbg2Client.class);
        when(mbg2.getActiveRecipientSummary("SKL0001")).thenReturn(java.util.Map.of("jumlah",50));
        SekolahController schoolController=new SekolahController(schools,sync,mbg2);
        schoolController.all(null,null,null,null,null);
        schoolController.get("SKL0001");
        schoolController.update(new UpdateSekolahPayload("SKL0001","DPR0001",100,"PIC","0812"));
        schoolController.synchronize();
        schoolController.activeRecipients("SKL0001");
        verify(schools).findById("SKL0001");
        verify(schools).updateAssignment(any(UpdateSekolahPayload.class));
        verify(sync).synchronize(true,true);
        verify(mbg2,times(2)).getActiveRecipientSummary("SKL0001");

        PengirimanService shipments=mock(PengirimanService.class);
        var payload=new KonfirmasiPayload("PGR0001","A1B2C3",java.time.OffsetDateTime.now(),
                "TERIMA",10,"BAIK","Penerima",null);
        new KonfirmasiController(shipments).confirm(payload);
        verify(shipments).confirm(payload);
    }
}
