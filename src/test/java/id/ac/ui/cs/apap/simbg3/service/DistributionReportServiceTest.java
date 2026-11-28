package id.ac.ui.cs.apap.simbg3.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import id.ac.ui.cs.apap.simbg3.api.ApiException;
import id.ac.ui.cs.apap.simbg3.model.Dapur;
import id.ac.ui.cs.apap.simbg3.model.JadwalDistribusi;
import id.ac.ui.cs.apap.simbg3.model.Pengiriman;
import id.ac.ui.cs.apap.simbg3.model.Sekolah;
import id.ac.ui.cs.apap.simbg3.model.StatusJadwal;
import id.ac.ui.cs.apap.simbg3.model.StatusPengiriman;
import id.ac.ui.cs.apap.simbg3.repository.JadwalDistribusiRepository;
import id.ac.ui.cs.apap.simbg3.repository.PengirimanRepository;
import id.ac.ui.cs.apap.simbg3.security.Actor;
import id.ac.ui.cs.apap.simbg3.security.ActorContext;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class DistributionReportServiceTest {
    private final JadwalDistribusiRepository schedules = mock(JadwalDistribusiRepository.class);
    private final PengirimanRepository shipments = mock(PengirimanRepository.class);
    private final DistributionReportService service = new DistributionReportService(schedules, shipments,
            new InternalRealizationService(shipments));

    @AfterEach void clearActor() { ActorContext.clear(); }

    @Test
    void beritaAcaraRequiresFinishedScheduleAndExcludesCancelledRows() {
        ActorContext.set(new Actor("admin", "admin", "Admin", "ADMIN", null));
        JadwalDistribusi schedule = schedule(StatusJadwal.SELESAI);
        when(schedules.findById("JDL0001")).thenReturn(Optional.of(schedule));
        when(shipments.findByJadwal_IdOrderByCreatedAtAsc("JDL0001"))
                .thenReturn(List.of(shipment("PGR0001", StatusPengiriman.DITERIMA, 100, 95),
                        shipment("PGR0002", StatusPengiriman.DIBATALKAN, 50, null)));
        var result = service.beritaAcara("JDL0001");
        assertEquals(1, result.totalPengiriman());
        assertEquals(100, result.porsiDikirim());
        assertEquals(95, result.porsiDiterima());
        assertEquals(5, result.porsiTerbuang());
    }

    @Test
    void rejectedShipmentHasZeroReceivedAndIncludesDeliveryDetails() {
        ActorContext.set(new Actor("admin", "admin", "Admin", "ADMIN", null));
        when(schedules.findById("JDL0001")).thenReturn(Optional.of(schedule(StatusJadwal.SELESAI)));
        Pengiriman rejected = shipment("PGR0003", StatusPengiriman.DITOLAK, 50, 8);
        rejected.setWaktuBerangkat(java.time.OffsetDateTime.parse("2026-10-10T07:00:00+07:00"));
        rejected.setWaktuDiterima(java.time.OffsetDateTime.parse("2026-10-10T08:00:00+07:00"));
        rejected.setNamaPenerimaSekolah("Ibu Sari");
        when(shipments.findByJadwal_IdOrderByCreatedAtAsc("JDL0001")).thenReturn(List.of(rejected));
        when(shipments.findAll()).thenReturn(List.of(rejected));

        var result = service.beritaAcara("JDL0001");

        var item = result.items().getFirst();
        assertEquals(0, item.jumlahPorsiDiterima());
        assertEquals(50, item.porsiTerbuang());
        assertEquals("Ibu Sari", item.namaPenerimaSekolah());
        assertEquals(rejected.getWaktuBerangkat(), item.waktuBerangkat());
        assertEquals(rejected.getWaktuDiterima(), item.waktuDiterima());
        var report = service.realisasi(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31), null, null);
        assertEquals(0, report.porsiDiterima());
        assertEquals(50, report.porsiTerbuang());
    }

    @Test
    void beritaAcaraRejectsDraft() {
        ActorContext.set(new Actor("admin", "admin", "Admin", "ADMIN", null));
        when(schedules.findById("JDL0001")).thenReturn(Optional.of(schedule(StatusJadwal.DRAF)));
        ApiException exception = assertThrows(ApiException.class, () -> service.beritaAcara("JDL0001"));
        assertEquals(HttpStatus.CONFLICT, exception.status());
        verifyNoInteractions(shipments);
    }

    @Test
    void reportFiltersFinalDeliveriesByDateAndReturnsZeroForEmptyPeriod() {
        ActorContext.set(new Actor("admin", "admin", "Admin", "ADMIN", null));
        when(shipments.findAll()).thenReturn(List.of(
                shipment("PGR0001", StatusPengiriman.DITERIMA_SEBAGIAN, 100, 80),
                shipment("PGR0002", StatusPengiriman.DIJADWALKAN, 100, null)));
        var result = service.realisasi(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31), null, null);
        assertEquals(1, result.totalPengiriman());
        assertEquals(100, result.porsiDikirim());
        assertEquals(80, result.porsiDiterima());
        assertEquals(20, result.porsiTerbuang());
        var empty = service.realisasi(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30), null, null);
        assertEquals(0, empty.totalPengiriman());
        assertTrue(empty.items().isEmpty());
    }

    @Test
    void reportRejectsReversedDates() {
        ActorContext.set(new Actor("admin", "admin", "Admin", "ADMIN", null));
        ApiException exception = assertThrows(ApiException.class, () -> service.realisasi(
                LocalDate.of(2026, 11, 1), LocalDate.of(2026, 10, 1), null, null));
        assertEquals(HttpStatus.BAD_REQUEST, exception.status());
    }

    @Test
    void kitchenRoleIsForcedToItsOwnKitchenAndCannotRequestAnotherKitchen(){
        ActorContext.set(new Actor("head","head","Head","KEPALA_SPPG","DPR0001"));
        ApiException forbidden=assertThrows(ApiException.class,()->service.realisasi(
                LocalDate.of(2026,10,1),LocalDate.of(2026,10,31),"DPR0002",null));
        assertEquals(HttpStatus.FORBIDDEN,forbidden.status());
        when(shipments.findAll()).thenReturn(List.of(shipment("PGR0001",StatusPengiriman.DITERIMA,10,10)));
        var scoped=service.realisasi(LocalDate.of(2026,10,1),LocalDate.of(2026,10,31),null,null);
        assertEquals("DPR0001",scoped.dapurId());
        assertEquals(1,scoped.totalPengiriman());
    }

    private JadwalDistribusi schedule(StatusJadwal status) {
        Dapur kitchen = new Dapur(); kitchen.setId("DPR0001"); kitchen.setNamaDapur("Dapur A");
        JadwalDistribusi schedule = new JadwalDistribusi(); schedule.setId("JDL0001");
        schedule.setDapur(kitchen); schedule.setTanggalDistribusi(LocalDate.of(2026, 10, 10)); schedule.setStatus(status);
        return schedule;
    }

    private Pengiriman shipment(String id, StatusPengiriman status, int sent, Integer received) {
        Sekolah school = new Sekolah(); school.setId("SKL0001"); school.setNamaSekolah("SD Merdeka");
        Pengiriman shipment = new Pengiriman(); shipment.setId(id); shipment.setSekolah(school); shipment.setStatus(status);
        shipment.setJumlahPorsiDikirim(sent); shipment.setJumlahPorsiDiterima(received);
        shipment.setJadwal(schedule(StatusJadwal.SELESAI)); return shipment;
    }
}
