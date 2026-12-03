package id.ac.ui.cs.apap.simbg3.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import id.ac.ui.cs.apap.simbg3.client.Mbg1Client;
import id.ac.ui.cs.apap.simbg3.dto.AlokasiPayload;
import id.ac.ui.cs.apap.simbg3.model.Dapur;
import id.ac.ui.cs.apap.simbg3.model.JadwalDistribusi;
import id.ac.ui.cs.apap.simbg3.model.Pengiriman;
import id.ac.ui.cs.apap.simbg3.model.RiwayatStatusPengiriman;
import id.ac.ui.cs.apap.simbg3.model.Sekolah;
import id.ac.ui.cs.apap.simbg3.model.StatusJadwal;
import id.ac.ui.cs.apap.simbg3.model.StatusPengiriman;
import id.ac.ui.cs.apap.simbg3.model.StatusSekolah;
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

class AlokasiServiceTest {
    private final JadwalDistribusiRepository schedules = mock(JadwalDistribusiRepository.class);
    private final SekolahRepository schools = mock(SekolahRepository.class);
    private final PengirimanRepository shipments = mock(PengirimanRepository.class);
    private final RiwayatStatusPengirimanRepository histories = mock(RiwayatStatusPengirimanRepository.class);
    private final Mbg1Client menus = mock(Mbg1Client.class);
    private final AlokasiService service = new AlokasiService(schedules, schools, shipments, histories, menus);

    @AfterEach
    void clearActor() { ActorContext.clear(); }

    @Test
    void createAllocationSnapshotsSchoolNeedAndWritesInitialHistory() {
        ActorContext.set(petugas());
        JadwalDistribusi schedule = schedule(1_000, 0);
        Sekolah school = school("SKL0001", 100);
        when(schedules.findById("JDL0001")).thenReturn(Optional.of(schedule));
        when(schools.findById("SKL0001")).thenReturn(Optional.of(school));
        when(menus.getApprovedMenus("SKL0001", schedule.getTanggalDistribusi()))
                .thenReturn(List.of(Map.of("id", "MNS0001")));

        var created = service.create("JDL0001", new AlokasiPayload("SKL0001", 120));

        assertTrue(created.id().matches("PGR\\d{4}"));
        assertEquals(StatusPengiriman.DIJADWALKAN, created.status());
        assertEquals(100, created.kebutuhanPorsi());
        assertEquals(120, schedule.getTotalPorsiDialokasikan());
        verify(shipments).save(any(Pengiriman.class));
        verify(histories).save(any(RiwayatStatusPengiriman.class));
    }

    @Test
    void createRejectsPortionsBelowSchoolNeedWithoutSaving() {
        ActorContext.set(petugas());
        JadwalDistribusi schedule = schedule(1_000, 0);
        when(schedules.findById("JDL0001")).thenReturn(Optional.of(schedule));
        when(schools.findById("SKL0001")).thenReturn(Optional.of(school("SKL0001", 100)));
        when(menus.getApprovedMenus("SKL0001", schedule.getTanggalDistribusi()))
                .thenReturn(List.of(Map.of("id", "MNS0001")));

        assertThrows(IllegalArgumentException.class,
                () -> service.create("JDL0001", new AlokasiPayload("SKL0001", 99)));

        verify(shipments, never()).save(any(Pengiriman.class));
        assertEquals(0, schedule.getTotalPorsiDialokasikan());
    }

    @Test
    void automaticGenerationIsAtomicWhenNeedExceedsRemainingPortions() {
        ActorContext.set(petugas());
        JadwalDistribusi schedule = schedule(150, 50);
        Sekolah school = school("SKL0001", 120);
        when(schedules.findById("JDL0001")).thenReturn(Optional.of(schedule));
        when(schools.findByDapur_IdAndStatus("DPR0001", StatusSekolah.AKTIF)).thenReturn(List.of(school));
        when(shipments.existsByJadwal_IdAndSekolah_IdAndStatusNot("JDL0001", "SKL0001", StatusPengiriman.DIBATALKAN))
                .thenReturn(false);

        IllegalStateException error = assertThrows(IllegalStateException.class, () -> service.generate("JDL0001"));

        assertTrue(error.getMessage().contains("Kekurangan 20 porsi"));
        assertTrue(error.getMessage().contains("tidak ada alokasi yang dibuat"));
        verify(shipments, never()).save(any(Pengiriman.class));
        verify(histories, never()).save(any(RiwayatStatusPengiriman.class));
        assertEquals(50, schedule.getTotalPorsiDialokasikan());
    }

    @Test
    void automaticGenerationCreatesApprovedAllocationsAndUpdatesCounter() {
        ActorContext.set(petugas());
        JadwalDistribusi schedule = schedule(500, 50);
        Sekolah school = school("SKL0001", 120);
        when(schedules.findById("JDL0001")).thenReturn(Optional.of(schedule));
        when(schools.findByDapur_IdAndStatus("DPR0001", StatusSekolah.AKTIF)).thenReturn(List.of(school));
        when(shipments.existsByJadwal_IdAndSekolah_IdAndStatusNot("JDL0001", "SKL0001", StatusPengiriman.DIBATALKAN))
                .thenReturn(false);
        when(menus.getApprovedMenus("SKL0001", schedule.getTanggalDistribusi()))
                .thenReturn(List.of(Map.of("id", "MNS0001")));

        var result = service.generate("JDL0001");

        assertEquals(1, result.pengiriman().size());
        assertEquals(170, result.totalPorsiDialokasikan());
        assertEquals(120, result.pengiriman().getFirst().jumlahPorsiDikirim());
        assertEquals(170, schedule.getTotalPorsiDialokasikan());
        verify(shipments).save(any(Pengiriman.class));
        verify(histories).save(any(RiwayatStatusPengiriman.class));
    }

    @Test
    void createWithoutApprovedMenuStillSavesWithNullMenuId() {
        ActorContext.set(petugas());
        JadwalDistribusi schedule = schedule(1_000, 0);
        when(schedules.findById("JDL0001")).thenReturn(Optional.of(schedule));
        when(schools.findById("SKL0001")).thenReturn(Optional.of(school("SKL0001", 100)));
        when(menus.getApprovedMenus("SKL0001", schedule.getTanggalDistribusi())).thenReturn(List.of());

        service.create("JDL0001", new AlokasiPayload("SKL0001", 100));

        var saved = org.mockito.ArgumentCaptor.forClass(Pengiriman.class);
        verify(shipments).save(saved.capture());
        assertEquals(null, saved.getValue().getMenuSiklusId());
        assertEquals(100, schedule.getTotalPorsiDialokasikan());
    }

    @Test
    void createWhenMbg1UnavailableStillSavesWithNullMenuId() {
        ActorContext.set(petugas());
        JadwalDistribusi schedule = schedule(1_000, 0);
        when(schedules.findById("JDL0001")).thenReturn(Optional.of(schedule));
        when(schools.findById("SKL0001")).thenReturn(Optional.of(school("SKL0001", 100)));
        when(menus.getApprovedMenus("SKL0001", schedule.getTanggalDistribusi())).thenThrow(
                new id.ac.ui.cs.apap.simbg3.api.ApiException(org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE, "MBG1 tidak tersedia"));

        service.create("JDL0001", new AlokasiPayload("SKL0001", 100));

        var saved = org.mockito.ArgumentCaptor.forClass(Pengiriman.class);
        verify(shipments).save(saved.capture());
        assertEquals(null, saved.getValue().getMenuSiklusId());
    }

    @Test
    void automaticGenerationStillCreatesAllocationWhenMbg1Unavailable() {
        ActorContext.set(petugas());
        JadwalDistribusi schedule = schedule(500, 50);
        Sekolah school = school("SKL0001", 120);
        when(schedules.findById("JDL0001")).thenReturn(Optional.of(schedule));
        when(schools.findByDapur_IdAndStatus("DPR0001", StatusSekolah.AKTIF)).thenReturn(List.of(school));
        when(shipments.existsByJadwal_IdAndSekolah_IdAndStatusNot("JDL0001", "SKL0001", StatusPengiriman.DIBATALKAN))
                .thenReturn(false);
        when(menus.getApprovedMenus("SKL0001", schedule.getTanggalDistribusi())).thenThrow(
                new id.ac.ui.cs.apap.simbg3.api.ApiException(org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE, "MBG1 tidak tersedia"));

        var result = service.generate("JDL0001");

        assertEquals(1, result.pengiriman().size());
        assertEquals(170, schedule.getTotalPorsiDialokasikan());
    }

    @Test
    void changingAndCancelingAllocationAdjustsCounter() {
        ActorContext.set(petugas());
        JadwalDistribusi schedule = schedule(500, 120);
        Pengiriman shipment = new Pengiriman();
        shipment.setId("PGR0001"); shipment.setJadwal(schedule); shipment.setSekolah(school("SKL0001", 100));
        shipment.setKebutuhanPorsi(100); shipment.setJumlahPorsiDikirim(120);
        shipment.setStatus(StatusPengiriman.DIJADWALKAN);
        when(shipments.findById("PGR0001")).thenReturn(Optional.of(shipment));

        service.changeAmount("PGR0001", 150);
        assertEquals(150, schedule.getTotalPorsiDialokasikan());
        assertEquals(150, shipment.getJumlahPorsiDikirim());
        verify(histories, never()).save(any(RiwayatStatusPengiriman.class));

        service.cancel("PGR0001", "Perubahan kebutuhan");
        assertEquals(StatusPengiriman.DIBATALKAN, shipment.getStatus());
        assertEquals(0, schedule.getTotalPorsiDialokasikan());
        verify(histories).save(any(RiwayatStatusPengiriman.class));
    }

    private Actor petugas() {
        return new Actor("USR0001", "petugas", "Petugas", "PETUGAS_SPPG", "DPR0001", null);
    }

    private JadwalDistribusi schedule(int total, int allocated) {
        Dapur kitchen = new Dapur(); kitchen.setId("DPR0001"); kitchen.setNamaDapur("Dapur A");
        JadwalDistribusi schedule = new JadwalDistribusi(); schedule.setId("JDL0001");
        schedule.setDapur(kitchen); schedule.setTanggalDistribusi(LocalDate.of(2026, 11, 26));
        schedule.setTotalPorsiTersedia(total); schedule.setTotalPorsiDialokasikan(allocated);
        schedule.setStatus(StatusJadwal.DRAF);
        return schedule;
    }

    private Sekolah school(String id, int need) {
        Dapur kitchen = new Dapur(); kitchen.setId("DPR0001"); kitchen.setNamaDapur("Dapur A");
        Sekolah school = new Sekolah(); school.setId(id); school.setNamaSekolah("SD Merdeka");
        school.setJenjang("SD");
        school.setDapur(kitchen); school.setKebutuhanPorsiHarian(need); school.setStatus(StatusSekolah.AKTIF);
        return school;
    }
}
