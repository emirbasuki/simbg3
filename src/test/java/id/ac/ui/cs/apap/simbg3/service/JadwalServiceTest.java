package id.ac.ui.cs.apap.simbg3.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;

import id.ac.ui.cs.apap.simbg3.client.Mbg1Client;
import id.ac.ui.cs.apap.simbg3.dto.JadwalPayload;
import id.ac.ui.cs.apap.simbg3.model.Dapur;
import id.ac.ui.cs.apap.simbg3.model.JadwalDistribusi;
import id.ac.ui.cs.apap.simbg3.model.Pengiriman;
import id.ac.ui.cs.apap.simbg3.model.RiwayatStatusPengiriman;
import id.ac.ui.cs.apap.simbg3.model.Sekolah;
import id.ac.ui.cs.apap.simbg3.model.StatusJadwal;
import id.ac.ui.cs.apap.simbg3.model.StatusPengiriman;
import id.ac.ui.cs.apap.simbg3.model.StatusSekolah;
import id.ac.ui.cs.apap.simbg3.repository.DapurRepository;
import id.ac.ui.cs.apap.simbg3.repository.JadwalDistribusiRepository;
import id.ac.ui.cs.apap.simbg3.repository.PengirimanRepository;
import id.ac.ui.cs.apap.simbg3.repository.RiwayatStatusPengirimanRepository;
import id.ac.ui.cs.apap.simbg3.repository.SekolahRepository;
import id.ac.ui.cs.apap.simbg3.security.Actor;
import id.ac.ui.cs.apap.simbg3.security.ActorContext;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class JadwalServiceTest {
    private final JadwalDistribusiRepository schedules = mock(JadwalDistribusiRepository.class);
    private final DapurRepository kitchens = mock(DapurRepository.class);
    private final SekolahRepository schools = mock(SekolahRepository.class);
    private final PengirimanRepository shipments = mock(PengirimanRepository.class);
    private final RiwayatStatusPengirimanRepository histories = mock(RiwayatStatusPengirimanRepository.class);
    private final Mbg1Client menus = mock(Mbg1Client.class);
    private final JadwalService service = new JadwalService(schedules, kitchens, schools, shipments, histories, menus);

    @AfterEach
    void clearActor() { ActorContext.clear(); }

    @Test
    void createRequiresAvailableApprovedMenuAndStartsAsDraft() {
        ActorContext.set(petugas());
        Dapur kitchen = kitchen();
        LocalDate date = LocalDate.now().plusDays(1);
        when(kitchens.findById("DPR0001")).thenReturn(Optional.of(kitchen));
        when(schedules.existsByDapur_IdAndTanggalDistribusiAndStatusNot("DPR0001", date, StatusJadwal.DIBATALKAN))
                .thenReturn(false);
        when(schools.findByDapur_IdAndStatus("DPR0001", StatusSekolah.AKTIF))
                .thenReturn(List.of(school(kitchen)));
        when(menus.getApprovedMenus("SKL0001", date)).thenReturn(List.of(Map.of("id", "MNS0001")));
        when(schedules.save(any(JadwalDistribusi.class))).thenAnswer(call -> call.getArgument(0));

        var created = service.create(new JadwalPayload("DPR0001", date, 500));

        assertTrue(created.id().matches("JDL\\d{4}"));
        assertEquals(StatusJadwal.DRAF, created.status());
        assertEquals(0, created.totalPorsiDialokasikan());
        verify(schedules).save(any(JadwalDistribusi.class));
    }

    @Test
    void createRejectsPastDateAndDoesNotCallMbg1() {
        ActorContext.set(petugas());
        when(kitchens.findById("DPR0001")).thenReturn(Optional.of(kitchen()));

        assertThrows(IllegalArgumentException.class, () -> service.create(
                new JadwalPayload("DPR0001", LocalDate.now().minusDays(1), 100)));

        verify(menus, never()).getApprovedMenus(any(), any());
        verify(schedules, never()).save(any(JadwalDistribusi.class));
    }

    @Test
    void listGetDetailAndUpdateExposeScopedScheduleData() {
        ActorContext.set(petugas());
        Dapur kitchen=kitchen();
        JadwalDistribusi schedule=schedule(kitchen);
        Sekolah school=school(kitchen);
        when(schedules.findAllByOrderByTanggalDistribusiDesc()).thenReturn(List.of(schedule));
        when(shipments.findByJadwal_IdAndStatusNot("JDL0001",StatusPengiriman.DIBATALKAN)).thenReturn(List.of());
        when(schools.findByDapur_IdAndStatus("DPR0001",StatusSekolah.AKTIF)).thenReturn(List.of(school));
        when(schedules.findById("JDL0001")).thenReturn(Optional.of(schedule));

        assertEquals(1,service.all(null,null,null,null,null).size());
        assertEquals(1,service.all("DRAF","DPR0001",schedule.getTanggalDistribusi(),
                schedule.getTanggalDistribusi(),"dapur").size());
        assertTrue(service.all(null,null,null,null,"tidak-ada").isEmpty());
        assertEquals("JDL0001",service.get("JDL0001").id());
        var detail=service.detail("JDL0001");
        assertEquals(400,detail.sisaPorsi());
        assertEquals(1,detail.sekolahBelumDialokasikan().size());

        var updated=service.update("JDL0001",250);
        assertEquals(250,updated.totalPorsiTersedia());
    }

    @Test
    void updateRejectsNonDraftAndCancelRejectsAlreadyDispatchedSchedule() {
        ActorContext.set(petugas());
        Dapur kitchen=kitchen();
        JadwalDistribusi schedule=schedule(kitchen);
        when(schedules.findById("JDL0001")).thenReturn(Optional.of(schedule));
        when(shipments.existsByJadwal_IdAndStatusIn("JDL0001",List.of(StatusPengiriman.DALAM_PERJALANAN,
                StatusPengiriman.DITERIMA,StatusPengiriman.DITERIMA_SEBAGIAN,StatusPengiriman.DITOLAK,
                StatusPengiriman.KEDALUWARSA,StatusPengiriman.GAGAL))).thenReturn(true);
        schedule.setStatus(StatusJadwal.FINAL);
        assertThrows(IllegalStateException.class,()->service.update("JDL0001",250));
        assertThrows(IllegalStateException.class,()->service.cancel("JDL0001","alasan"));
    }

    @Test
    void finalizeRequiresEveryActiveSchoolButNotMenuRecheck() {
        ActorContext.set(new Actor("USR0002", "kepala", "Kepala", "KEPALA_SPPG", "DPR0001", null));
        Dapur kitchen = kitchen();
        JadwalDistribusi schedule = schedule(kitchen);
        Sekolah school = school(kitchen);
        Pengiriman shipment = new Pengiriman();
        shipment.setId("PGR0001"); shipment.setJadwal(schedule); shipment.setSekolah(school);
        shipment.setMenuSiklusId("MNS0001"); shipment.setStatus(StatusPengiriman.DIJADWALKAN);
        when(schedules.findById("JDL0001")).thenReturn(Optional.of(schedule));
        when(schools.findByDapur_IdAndStatus("DPR0001", StatusSekolah.AKTIF)).thenReturn(List.of(school));
        when(shipments.findByJadwal_IdAndStatusNot("JDL0001", StatusPengiriman.DIBATALKAN))
                .thenReturn(List.of(shipment));

        var result = service.finalizeSchedule("JDL0001");

        assertEquals(StatusJadwal.FINAL, result.status());
        verify(menus, never()).getApprovedMenus(any(), any());
    }

    @Test
    void copyScheduleUsesCurrentSchoolNeedAndExistingReserve() {
        ActorContext.set(petugas());
        Dapur kitchen = kitchen();
        kitchen.setKapasitasProduksiHarian(200);
        JadwalDistribusi source = schedule(kitchen);
        source.setTotalPorsiTersedia(500);
        Sekolah school = school(kitchen);
        school.setKebutuhanPorsiHarian(120);
        Pengiriman old = new Pengiriman();
        old.setId("PGR0001"); old.setJadwal(source); old.setSekolah(school);
        old.setKebutuhanPorsi(100); old.setJumlahPorsiDikirim(150); old.setStatus(StatusPengiriman.DITERIMA);
        when(schedules.findById("JDL0001")).thenReturn(Optional.of(source));
        when(schedules.existsByDapur_IdAndTanggalDistribusiAndStatusNot("DPR0001", LocalDate.now().plusDays(2), StatusJadwal.DIBATALKAN))
                .thenReturn(false);
        when(shipments.findByJadwal_IdOrderByCreatedAtAsc("JDL0001")).thenReturn(List.of(old));
        when(schools.findByDapur_IdAndStatus("DPR0001", StatusSekolah.AKTIF)).thenReturn(List.of(school));
        when(menus.getApprovedMenus("SKL0001", LocalDate.now().plusDays(2)))
                .thenReturn(List.of(Map.of("id", "MNS0002")));
        when(schedules.save(any(JadwalDistribusi.class))).thenAnswer(call -> call.getArgument(0));
        when(shipments.save(any(Pengiriman.class))).thenAnswer(call -> call.getArgument(0));

        var result = service.copySchedule("JDL0001", LocalDate.now().plusDays(2));

        assertEquals(170, result.totalPorsiDialokasikan());
        assertEquals(200, result.totalPorsiTersedia());
        assertEquals(170, result.pengiriman().getFirst().jumlahPorsiDikirim());
        assertEquals("SKL0001", result.pengiriman().getFirst().sekolahId());
        verify(schedules).save(any(JadwalDistribusi.class));
        verify(shipments).save(any(Pengiriman.class));
        verify(histories).save(any(RiwayatStatusPengiriman.class));
    }

    @Test
    void copyScheduleKeepsSchoolWithNullMenuWhenMbg1Unavailable() {
        ActorContext.set(petugas());
        Dapur kitchen = kitchen();
        kitchen.setKapasitasProduksiHarian(200);
        JadwalDistribusi source = schedule(kitchen);
        source.setTotalPorsiTersedia(500);
        Sekolah school = school(kitchen);
        school.setKebutuhanPorsiHarian(120);
        Pengiriman old = new Pengiriman();
        old.setId("PGR0001"); old.setJadwal(source); old.setSekolah(school);
        old.setKebutuhanPorsi(120); old.setJumlahPorsiDikirim(120); old.setStatus(StatusPengiriman.DITERIMA);
        when(schedules.findById("JDL0001")).thenReturn(Optional.of(source));
        when(shipments.findByJadwal_IdOrderByCreatedAtAsc("JDL0001")).thenReturn(List.of(old));
        when(menus.getApprovedMenus("SKL0001", LocalDate.now().plusDays(2))).thenThrow(
                new id.ac.ui.cs.apap.simbg3.api.ApiException(org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE, "MBG1 tidak tersedia"));
        when(schedules.save(any(JadwalDistribusi.class))).thenAnswer(call -> call.getArgument(0));
        when(shipments.save(any(Pengiriman.class))).thenAnswer(call -> call.getArgument(0));

        var result = service.copySchedule("JDL0001", LocalDate.now().plusDays(2));

        assertEquals(1, result.pengiriman().size());
        assertEquals(120, result.totalPorsiDialokasikan());
    }

    @Test
    void cancellingScheduleRecordsAutomaticReasonForEveryShipment() {
        ActorContext.set(new Actor("USR0002", "kepala", "Kepala", "KEPALA_SPPG", "DPR0001", null));
        Dapur kitchen = kitchen();
        JadwalDistribusi schedule = schedule(kitchen);
        Pengiriman shipment = new Pengiriman(); shipment.setId("PGR0001"); shipment.setJadwal(schedule);
        shipment.setSekolah(school(kitchen)); shipment.setStatus(StatusPengiriman.DIJADWALKAN);
        shipment.setJumlahPorsiDikirim(100);
        when(schedules.findById("JDL0001")).thenReturn(Optional.of(schedule));
        when(shipments.existsByJadwal_IdAndStatusIn("JDL0001", List.of(StatusPengiriman.DALAM_PERJALANAN,
                StatusPengiriman.DITERIMA, StatusPengiriman.DITERIMA_SEBAGIAN, StatusPengiriman.DITOLAK,
                StatusPengiriman.KEDALUWARSA, StatusPengiriman.GAGAL))).thenReturn(false);
        when(shipments.findByJadwal_IdAndStatusNot("JDL0001", StatusPengiriman.DIBATALKAN)).thenReturn(List.of(shipment));
        when(histories.existsById(any())).thenReturn(false);

        var result = service.cancel("JDL0001", "alasan operator");

        assertEquals(StatusJadwal.DIBATALKAN, result.status());
        assertEquals(StatusPengiriman.DIBATALKAN, shipment.getStatus());
        assertEquals(0, schedule.getTotalPorsiDialokasikan());
        var saved = org.mockito.ArgumentCaptor.forClass(RiwayatStatusPengiriman.class);
        verify(histories).save(saved.capture());
        assertEquals("Dibatalkan otomatis karena jadwal dibatalkan", saved.getValue().getKeterangan());
    }

    private Actor petugas() {
        return new Actor("USR0001", "petugas", "Petugas", "PETUGAS_SPPG", "DPR0001", null);
    }

    private Dapur kitchen() {
        Dapur kitchen = new Dapur(); kitchen.setId("DPR0001"); kitchen.setNamaDapur("Dapur A");
        kitchen.setStatus("AKTIF"); kitchen.setKapasitasProduksiHarian(1_000);
        return kitchen;
    }

    private JadwalDistribusi schedule(Dapur kitchen) {
        JadwalDistribusi schedule = new JadwalDistribusi(); schedule.setId("JDL0001");
        schedule.setDapur(kitchen); schedule.setTanggalDistribusi(LocalDate.now().plusDays(1));
        schedule.setTotalPorsiTersedia(500); schedule.setTotalPorsiDialokasikan(100);
        schedule.setStatus(StatusJadwal.DRAF);
        return schedule;
    }

    private Sekolah school(Dapur kitchen) {
        Sekolah school = new Sekolah(); school.setId("SKL0001"); school.setNamaSekolah("SD Merdeka");
        school.setDapur(kitchen); school.setKebutuhanPorsiHarian(100); school.setStatus(StatusSekolah.AKTIF);
        school.setJenjang("SD");
        return school;
    }
}
