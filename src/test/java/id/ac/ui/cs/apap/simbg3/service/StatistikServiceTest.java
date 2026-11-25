package id.ac.ui.cs.apap.simbg3.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import id.ac.ui.cs.apap.simbg3.model.*;
import id.ac.ui.cs.apap.simbg3.repository.PengirimanRepository;
import id.ac.ui.cs.apap.simbg3.security.Actor;
import id.ac.ui.cs.apap.simbg3.security.ActorContext;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class StatistikServiceTest {
    private final PengirimanRepository shipments = mock(PengirimanRepository.class);
    private final StatistikService service = new StatistikService(shipments);
    @AfterEach void clearActor() { ActorContext.clear(); }

    @Test
    void monthlyStatisticsCountTerminalStatusesAndWasteByPeriod() {
        ActorContext.set(new Actor("admin", "admin", "Admin", "ADMIN", null));
        when(shipments.findAll()).thenReturn(List.of(
                shipment(StatusPengiriman.DITERIMA, 100, 100, LocalDate.of(2026, 1, 4)),
                shipment(StatusPengiriman.DITERIMA_SEBAGIAN, 100, 70, LocalDate.of(2026, 1, 5)),
                shipment(StatusPengiriman.DITOLAK, 40, 0, LocalDate.of(2026, 4, 5)),
                shipment(StatusPengiriman.GAGAL, 20, 0, LocalDate.of(2026, 10, 5)),
                shipment(StatusPengiriman.DALAM_PERJALANAN, 80, null, LocalDate.of(2026, 1, 6)),
                shipment(StatusPengiriman.DITERIMA, 80, 80, LocalDate.of(2025, 1, 4))));

        var monthly = service.get("bulanan", 2026);

        assertEquals(12, monthly.items().size());
        assertEquals("Januari", monthly.items().getFirst().label());
        assertEquals(1, monthly.items().getFirst().diterima());
        assertEquals(1, monthly.items().getFirst().diterimaSebagian());
        assertEquals(30, monthly.items().getFirst().porsiTerbuang());
        assertEquals(1, monthly.items().get(3).ditolak());
        assertEquals(1, monthly.items().get(9).gagal());
        assertEquals(20, monthly.items().get(9).porsiTerbuang());
    }

    @Test
    void quarterlyStatisticsAndInvalidArguments() {
        ActorContext.set(new Actor("admin", "admin", "Admin", "ADMIN", null));
        when(shipments.findAll()).thenReturn(List.of(shipment(StatusPengiriman.KEDALUWARSA, 10, 0, LocalDate.of(2026, 12, 2))));
        var quarterly = service.get("KUARTAL", 2026);
        assertEquals(4, quarterly.items().size());
        assertEquals(1, quarterly.items().get(3).kedaluwarsa());
        assertEquals(10, quarterly.items().get(3).porsiTerbuang());
        assertThrows(IllegalArgumentException.class, () -> service.get("TAHUNAN", 2026));
        assertThrows(IllegalArgumentException.class, () -> service.get("KUARTAL", 0));
    }

    private Pengiriman shipment(StatusPengiriman status, int sent, Integer received, LocalDate date) {
        Dapur kitchen = new Dapur(); kitchen.setId("DPR0001");
        JadwalDistribusi schedule = new JadwalDistribusi(); schedule.setDapur(kitchen); schedule.setTanggalDistribusi(date);
        Sekolah school = new Sekolah(); school.setId("SKL0001");
        Pengiriman row = new Pengiriman(); row.setJadwal(schedule); row.setSekolah(school); row.setStatus(status);
        row.setJumlahPorsiDikirim(sent); row.setJumlahPorsiDiterima(received); row.setDapurId("DPR0001");
        return row;
    }
}
