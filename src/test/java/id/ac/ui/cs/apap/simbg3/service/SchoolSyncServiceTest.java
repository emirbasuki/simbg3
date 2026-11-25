package id.ac.ui.cs.apap.simbg3.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import id.ac.ui.cs.apap.simbg3.api.ApiException;
import id.ac.ui.cs.apap.simbg3.client.Mbg2Client;
import id.ac.ui.cs.apap.simbg3.model.*;
import id.ac.ui.cs.apap.simbg3.repository.*;
import java.time.OffsetDateTime;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class SchoolSyncServiceTest {
    private final SekolahRepository schools = mock(SekolahRepository.class);
    private final Mbg2Client mbg2 = mock(Mbg2Client.class);
    private final PengirimanRepository shipments = mock(PengirimanRepository.class);
    private final RiwayatStatusPengirimanRepository histories = mock(RiwayatStatusPengirimanRepository.class);
    private final SchoolSyncService service = new SchoolSyncService(schools, mbg2, shipments, histories);

    @Test
    void fullSyncCreatesReplicasAndNormalizesMasterData() {
        when(mbg2.getSchools(null)).thenReturn(List.of(Map.of(
                "id", "SKL0042", "npsn", "12345678", "namaSekolah", "SMA Contoh",
                "jenjang", "SMA/SMK", "statusMitra", "AKTIF", "jalan", "Jl. Mawar",
                "kecamatan", Map.of("nama", "Beji"), "updatedAt", "2026-11-25T10:00:00Z"),
                Map.of("id", "INVALID", "namaSekolah", "Diabaikan")));
        when(schools.existsById("SKL0042")).thenReturn(false);
        when(schools.findById("SKL0042")).thenReturn(Optional.empty());
        when(schools.save(any(Sekolah.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Map<String, Object> result = service.synchronize(true, true);

        assertEquals(1, result.get("jumlahDitambahkan"));
        assertEquals(0, result.get("jumlahDiperbarui"));
        assertTrue(result.get("waktuSinkron") instanceof OffsetDateTime);
        var captor = org.mockito.ArgumentCaptor.forClass(Sekolah.class);
        verify(schools).save(captor.capture());
        Sekolah replica = captor.getValue();
        assertEquals("SMA_SMK", replica.getJenjang());
        assertEquals("Jl. Mawar, Beji", replica.getAlamat());
        assertEquals(StatusSekolah.AKTIF, replica.getStatus());
        assertEquals("+07:00", replica.getUpdatedAtMbg2().getOffset().toString());
        assertNull(replica.getDapur());
    }

    @Test
    void incrementalSyncCountsExistingReplicasAsUpdated() {
        Sekolah existing = new Sekolah(); existing.setId("SKL0001"); existing.setStatus(StatusSekolah.AKTIF);
        when(schools.findAll()).thenReturn(List.of(existing));
        when(mbg2.getSchools(any())).thenReturn(List.of(Map.of("id", "SKL0001", "status", "AKTIF",
                "jenjang", "SMP", "alamat", "Alamat")));
        when(schools.existsById("SKL0001")).thenReturn(true);
        when(schools.findById("SKL0001")).thenReturn(Optional.of(existing));
        when(schools.save(any(Sekolah.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var result = service.synchronize(false, false);

        assertEquals(1, result.get("jumlahDiperbarui"));
        assertEquals("SMP", existing.getJenjang());
    }

    @Test
    void manualFailureReports503AndScheduledFailureKeepsLastReplica() {
        when(mbg2.getSchools(any())).thenThrow(new IllegalStateException("offline"));
        ApiException error = assertThrows(ApiException.class, () -> service.synchronize(true, true));
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, error.status());
        assertTrue(error.getMessage().contains("MBG2"));

        when(schools.findAll()).thenReturn(List.of());
        var result = service.synchronize(false, false);
        assertEquals(true, result.get("gagal"));
        assertEquals(0, result.get("jumlahDitambahkan"));
    }

    @Test
    void synchronizingNonactiveSchoolCancelsItsDraftShipmentAndWritesAudit() {
        Sekolah school = new Sekolah(); school.setId("SKL0001"); school.setStatus(StatusSekolah.AKTIF);
        Dapur kitchen = new Dapur(); kitchen.setId("DPR0001");
        JadwalDistribusi schedule = new JadwalDistribusi(); schedule.setId("JDL0001");
        schedule.setDapur(kitchen); schedule.setStatus(StatusJadwal.DRAF); schedule.setTotalPorsiDialokasikan(100);
        Pengiriman shipment = new Pengiriman(); shipment.setId("PGR0001"); shipment.setSekolah(school);
        shipment.setJadwal(schedule); shipment.setJumlahPorsiDikirim(40); shipment.setStatus(StatusPengiriman.DIJADWALKAN);
        when(schools.findById("SKL0001")).thenReturn(Optional.of(school));
        when(schools.save(any(Sekolah.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(shipments.findBySekolah_IdOrderByJadwal_TanggalDistribusiDesc("SKL0001")).thenReturn(List.of(shipment));
        when(histories.existsById(any())).thenReturn(false);

        service.synchronizeOne(Map.of("id", "SKL0001", "statusMitra", "NONAKTIF", "jenjang", "SD"));

        assertEquals(StatusPengiriman.DIBATALKAN, shipment.getStatus());
        assertEquals(60, schedule.getTotalPorsiDialokasikan());
        verify(histories).save(any(RiwayatStatusPengiriman.class));
    }

    @Test
    void invalidSingleSchoolIdIsRejected() {
        ApiException error = assertThrows(ApiException.class, () -> service.synchronizeOne(Map.of("id", "bad")));
        assertEquals(HttpStatus.BAD_REQUEST, error.status());
        verifyNoInteractions(schools);
    }

    @Test
    void concurrentSyncIsSkippedForSchedulerAndRejectedForManualRequest() throws Exception {
        var field=SchoolSyncService.class.getDeclaredField("running");
        field.setAccessible(true);
        var running=(java.util.concurrent.atomic.AtomicBoolean)field.get(service);
        running.set(true);
        try {
            var skipped=service.synchronize(false,false);
            assertEquals(true,skipped.get("dilewati"));
            ApiException conflict=assertThrows(ApiException.class,()->service.synchronize(false,true));
            assertEquals(HttpStatus.CONFLICT,conflict.status());
            verifyNoInteractions(mbg2);
        } finally { running.set(false); }
    }

    @Test
    void scheduledSyncUsesIncrementalCursorAndAcceptsFallbackFields(){
        when(schools.findAll()).thenReturn(List.of());
        when(mbg2.getSchools(null)).thenReturn(List.of(Map.of("id","SKL0099","nama","Sekolah Uji",
                "jenjang","Pendidikan Khusus","status","AKTIF","desa",Map.of("name","Depok"),
                "updatedAt","not-a-timestamp")));
        when(schools.existsById("SKL0099")).thenReturn(false);
        when(schools.findById("SKL0099")).thenReturn(Optional.empty());
        when(schools.save(any(Sekolah.class))).thenAnswer(call->call.getArgument(0));

        service.scheduledSync();

        var captor=org.mockito.ArgumentCaptor.forClass(Sekolah.class);
        verify(schools).save(captor.capture());
        assertEquals("Sekolah Uji",captor.getValue().getNamaSekolah());
        assertEquals("Depok",captor.getValue().getAlamat());
        assertEquals("PENDIDIKAN_KHUSUS",captor.getValue().getJenjang());
        assertNull(captor.getValue().getUpdatedAtMbg2());
    }

    @Test
    void fullSyncDeactivationCancelsDraftDeliveriesAndKeepsAudit(){
        Sekolah school=new Sekolah();school.setId("SKL0001");school.setStatus(StatusSekolah.AKTIF);
        Dapur kitchen=new Dapur();kitchen.setId("DPR0001");
        JadwalDistribusi schedule=new JadwalDistribusi();schedule.setId("JDL0001");schedule.setDapur(kitchen);
        schedule.setStatus(StatusJadwal.DRAF);schedule.setTotalPorsiDialokasikan(50);
        Pengiriman shipment=new Pengiriman();shipment.setId("PGR0001");shipment.setSekolah(school);shipment.setJadwal(schedule);
        shipment.setJumlahPorsiDikirim(50);shipment.setStatus(StatusPengiriman.DIJADWALKAN);
        when(mbg2.getSchools(null)).thenReturn(List.of(Map.of("id","SKL0001","statusMitra","NONAKTIF")));
        when(schools.existsById("SKL0001")).thenReturn(true);
        when(schools.findById("SKL0001")).thenReturn(Optional.of(school));
        when(schools.save(any(Sekolah.class))).thenAnswer(call->call.getArgument(0));
        when(shipments.findBySekolah_IdOrderByJadwal_TanggalDistribusiDesc("SKL0001")).thenReturn(List.of(shipment));
        when(histories.existsById(any())).thenReturn(false);

        service.synchronize(true,true);

        assertEquals(StatusSekolah.NONAKTIF,school.getStatus());
        assertEquals(StatusPengiriman.DIBATALKAN,shipment.getStatus());
        assertEquals(0,schedule.getTotalPorsiDialokasikan());
        verify(histories).save(any(RiwayatStatusPengiriman.class));
    }
}
