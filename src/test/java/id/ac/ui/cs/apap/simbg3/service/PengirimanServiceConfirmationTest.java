package id.ac.ui.cs.apap.simbg3.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import id.ac.ui.cs.apap.simbg3.api.ApiException;
import id.ac.ui.cs.apap.simbg3.model.Dapur;
import id.ac.ui.cs.apap.simbg3.model.JadwalDistribusi;
import id.ac.ui.cs.apap.simbg3.model.Kurir;
import id.ac.ui.cs.apap.simbg3.model.Pengiriman;
import id.ac.ui.cs.apap.simbg3.model.Sekolah;
import id.ac.ui.cs.apap.simbg3.model.StatusPengiriman;
import id.ac.ui.cs.apap.simbg3.repository.JadwalDistribusiRepository;
import id.ac.ui.cs.apap.simbg3.repository.KurirRepository;
import id.ac.ui.cs.apap.simbg3.repository.PengirimanRepository;
import id.ac.ui.cs.apap.simbg3.repository.RiwayatStatusPengirimanRepository;
import id.ac.ui.cs.apap.simbg3.security.Actor;
import id.ac.ui.cs.apap.simbg3.security.ActorContext;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class PengirimanServiceConfirmationTest {
    private final PengirimanRepository shipments = mock(PengirimanRepository.class);
    private final PengirimanService service = new PengirimanService(shipments, mock(JadwalDistribusiRepository.class),
            mock(KurirRepository.class), mock(RiwayatStatusPengirimanRepository.class));

    @AfterEach void clearActor() { ActorContext.clear(); }

    @Test
    void confirmationCodeCheckUsesSchoolIdClaim() {
        ActorContext.set(new Actor("USR0099", "operator", "Operator", "OPERATOR_SEKOLAH", null, "SKL0001"));
        when(shipments.findById("PGR0001")).thenReturn(Optional.of(shipment("SKL0001")));

        var summary = service.checkConfirmation("PGR0001", "abc123");

        assertEquals("PGR0001", summary.id());
        assertEquals("SD Merdeka", summary.namaSekolah());
        assertEquals("Dapur A", summary.namaDapur());
        assertEquals(100, summary.jumlahPorsiDikirim());
    }

    @Test
    void wrongSchoolGetsGenericBadRequest() {
        ActorContext.set(new Actor("USR0001", "operator", "Operator", "OPERATOR_SEKOLAH", null, "SKL0002"));
        when(shipments.findById("PGR0001")).thenReturn(Optional.of(shipment("SKL0001")));

        ApiException error = assertThrows(ApiException.class, () -> service.checkConfirmation("PGR0001", "ABC123"));
        assertEquals(HttpStatus.BAD_REQUEST, error.status());
        assertEquals("ID pengiriman atau kode konfirmasi tidak valid", error.getMessage());
    }

    private Pengiriman shipment(String schoolId) {
        Sekolah school = new Sekolah(); school.setId(schoolId); school.setNamaSekolah("SD Merdeka");
        Dapur kitchen = new Dapur(); kitchen.setId("DPR0001"); kitchen.setNamaDapur("Dapur A");
        JadwalDistribusi schedule = new JadwalDistribusi(); schedule.setId("JDL0001"); schedule.setDapur(kitchen);
        Kurir courier = new Kurir(); courier.setNama("Budi");
        Pengiriman shipment = new Pengiriman(); shipment.setId("PGR0001"); shipment.setSekolah(school);
        shipment.setJadwal(schedule); shipment.setKurir(courier); shipment.setStatus(StatusPengiriman.DALAM_PERJALANAN);
        shipment.setKodeKonfirmasi("ABC123"); shipment.setJumlahPorsiDikirim(100);
        return shipment;
    }
}
