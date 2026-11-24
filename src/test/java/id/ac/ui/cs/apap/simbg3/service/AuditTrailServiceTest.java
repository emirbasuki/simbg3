package id.ac.ui.cs.apap.simbg3.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import id.ac.ui.cs.apap.simbg3.api.ApiException;
import id.ac.ui.cs.apap.simbg3.model.Dapur;
import id.ac.ui.cs.apap.simbg3.model.JadwalDistribusi;
import id.ac.ui.cs.apap.simbg3.model.Pengiriman;
import id.ac.ui.cs.apap.simbg3.model.RiwayatStatusPengiriman;
import id.ac.ui.cs.apap.simbg3.model.Sekolah;
import id.ac.ui.cs.apap.simbg3.model.StatusPengiriman;
import id.ac.ui.cs.apap.simbg3.repository.RiwayatStatusPengirimanRepository;
import id.ac.ui.cs.apap.simbg3.security.Actor;
import id.ac.ui.cs.apap.simbg3.security.ActorContext;
import java.time.OffsetDateTime;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class AuditTrailServiceTest {
    private final RiwayatStatusPengirimanRepository repository = mock(RiwayatStatusPengirimanRepository.class);
    private final AuditTrailService service = new AuditTrailService(repository);
    @AfterEach void clearActor() { ActorContext.clear(); }

    @Test
    void filtersAndPaginatesHistoryNewestFirst() {
        ActorContext.set(new Actor("admin", "admin", "Admin", "ADMIN", null));
        var old = history("RSP0001", "PGR0001", OffsetDateTime.parse("2026-10-01T08:00:00+07:00"));
        var recent = history("RSP0002", "PGR0001", OffsetDateTime.parse("2026-10-02T08:00:00+07:00"));
        when(repository.findAll()).thenReturn(List.of(old, recent));
        var page = service.search("PGR0001", "DITERIMA", "usr-1", "MANUAL", null, null, 0, 1);
        assertEquals(2, page.totalElements());
        assertEquals("RSP0002", page.items().getFirst().id());
        var second = service.search(null, null, null, null, null, null, 1, 1);
        assertEquals("RSP0001", second.items().getFirst().id());
    }

    @Test
    void rejectsInvalidPaginationAndDateRange() {
        ActorContext.set(new Actor("admin", "admin", "Admin", "ADMIN", null));
        ApiException invalidPage = assertThrows(ApiException.class,
                () -> service.search(null, null, null, null, null, null, -1, 20));
        assertEquals(HttpStatus.BAD_REQUEST, invalidPage.status());
        ApiException invalidDate = assertThrows(ApiException.class,
                () -> service.search(null, null, null, null, java.time.LocalDate.of(2026, 10, 2),
                        java.time.LocalDate.of(2026, 10, 1), 0, 20));
        assertEquals(HttpStatus.BAD_REQUEST, invalidDate.status());
    }

    private RiwayatStatusPengiriman history(String id, String shipmentId, OffsetDateTime time) {
        Dapur kitchen = new Dapur(); kitchen.setId("DPR0001"); kitchen.setNamaDapur("Dapur A");
        Sekolah school = new Sekolah(); school.setId("SKL0001"); school.setNamaSekolah("SD Merdeka");
        JadwalDistribusi schedule = new JadwalDistribusi(); schedule.setDapur(kitchen);
        Pengiriman shipment = new Pengiriman(); shipment.setId(shipmentId); shipment.setSekolah(school);
        shipment.setJadwal(schedule); shipment.setNamaDapur("Dapur A");
        RiwayatStatusPengiriman row = new RiwayatStatusPengiriman(); row.setId(id); row.setPengiriman(shipment);
        row.setStatusBaru(StatusPengiriman.DITERIMA); row.setTanggalPerubahan(time); row.setDilakukanOleh("usr-1");
        row.setSumber("MANUAL"); row.setNamaPelaku("Operator"); return row;
    }
}
