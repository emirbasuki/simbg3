package id.ac.ui.cs.apap.simbg3.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import id.ac.ui.cs.apap.simbg3.api.ApiException;
import id.ac.ui.cs.apap.simbg3.model.*;
import id.ac.ui.cs.apap.simbg3.repository.PengirimanRepository;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class InternalRealizationServiceTest {
    private final PengirimanRepository shipments = mock(PengirimanRepository.class);
    private final InternalRealizationService service = new InternalRealizationService(shipments);

    @Test
    void groupsFinalShipmentBySchoolKitchenAndMonthAndCalculatesWaste() {
        Pengiriman accepted = shipment("PGR0001", StatusPengiriman.DITERIMA, 100, 90, LocalDate.of(2026, 11, 3));
        Pengiriman failed = shipment("PGR0002", StatusPengiriman.GAGAL, 50, 50, LocalDate.of(2026, 11, 4));
        Pengiriman inTransit = shipment("PGR0003", StatusPengiriman.DALAM_PERJALANAN, 40, null, LocalDate.of(2026, 11, 5));
        when(shipments.findAll()).thenReturn(List.of(accepted, failed, inTransit));

        var schools = service.calculate("sekolah", null, null, null, null);
        assertEquals(2, schools.totalPengiriman());
        assertEquals(150, schools.porsiDikirim());
        assertEquals(90, schools.porsiDiterima());
        assertEquals(60, schools.porsiTerbuang());
        assertEquals("SKL0001", schools.items().getFirst().key());

        var months = service.calculate("BULAN", null, null, null, null);
        assertEquals("2026-11", months.items().getFirst().key());
        var kitchen = service.calculate("DAPUR", null, null, "DPR0001", "SKL0001");
        assertEquals(2, kitchen.totalPengiriman());
        assertEquals("Dapur A", kitchen.items().getFirst().nama());
    }

    @Test
    void invalidGroupAndReversedRangeAreBadRequests() {
        ApiException group = assertThrows(ApiException.class, () -> service.calculate("KURIR", null, null, null, null));
        assertEquals(HttpStatus.BAD_REQUEST, group.status());
        ApiException range = assertThrows(ApiException.class, () -> service.calculate("SEKOLAH",
                LocalDate.of(2026, 11, 2), LocalDate.of(2026, 11, 1), null, null));
        assertEquals(HttpStatus.BAD_REQUEST, range.status());
    }

    private Pengiriman shipment(String id, StatusPengiriman status, int sent, Integer received, LocalDate date) {
        Dapur kitchen = new Dapur(); kitchen.setId("DPR0001"); kitchen.setNamaDapur("Dapur A");
        JadwalDistribusi schedule = new JadwalDistribusi(); schedule.setId("JDL0001");
        schedule.setDapur(kitchen); schedule.setTanggalDistribusi(date);
        Sekolah school = new Sekolah(); school.setId("SKL0001"); school.setNamaSekolah("Sekolah A");
        Pengiriman shipment = new Pengiriman(); shipment.setId(id); shipment.setJadwal(schedule); shipment.setSekolah(school);
        shipment.setDapurId("DPR0001"); shipment.setNamaDapur("Dapur A"); shipment.setStatus(status);
        shipment.setJumlahPorsiDikirim(sent); shipment.setJumlahPorsiDiterima(received);
        return shipment;
    }
}
