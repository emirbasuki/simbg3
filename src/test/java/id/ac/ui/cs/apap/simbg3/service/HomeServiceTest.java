package id.ac.ui.cs.apap.simbg3.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import id.ac.ui.cs.apap.simbg3.model.Dapur;
import id.ac.ui.cs.apap.simbg3.model.JadwalDistribusi;
import id.ac.ui.cs.apap.simbg3.model.Pengiriman;
import id.ac.ui.cs.apap.simbg3.model.Sekolah;
import id.ac.ui.cs.apap.simbg3.model.StatusPengiriman;
import id.ac.ui.cs.apap.simbg3.repository.JadwalDistribusiRepository;
import id.ac.ui.cs.apap.simbg3.repository.PengirimanRepository;
import id.ac.ui.cs.apap.simbg3.security.Actor;
import id.ac.ui.cs.apap.simbg3.security.ActorContext;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class HomeServiceTest {
    private final JadwalDistribusiRepository schedules = mock(JadwalDistribusiRepository.class);
    private final PengirimanRepository shipments = mock(PengirimanRepository.class);
    private final HomeService service = new HomeService(schedules, shipments);

    @AfterEach void clearActor() { ActorContext.clear(); }

    @Test
    void summarizesTodayAndTerminalActivityForTheCurrentMonth() {
        ActorContext.set(new Actor("USR0001", "admin", "Admin", "ADMIN", null));
        LocalDate today = LocalDate.now(java.time.ZoneId.of("Asia/Jakarta"));
        Dapur kitchen = new Dapur(); kitchen.setId("DPR0001"); kitchen.setNamaDapur("Dapur A");
        JadwalDistribusi schedule = new JadwalDistribusi(); schedule.setId("JDL0001");
        schedule.setDapur(kitchen); schedule.setTanggalDistribusi(today); schedule.setTotalPorsiTersedia(100);
        schedule.setTotalPorsiDialokasikan(30);
        when(schedules.findAllByOrderByTanggalDistribusiDesc()).thenReturn(List.of(schedule));
        Pengiriman accepted = shipment(schedule, StatusPengiriman.DITERIMA, 10, 9);
        Pengiriman failed = shipment(schedule, StatusPengiriman.GAGAL, 5, null);
        Pengiriman travelling = shipment(schedule, StatusPengiriman.DALAM_PERJALANAN, 15, null);
        when(shipments.findAll()).thenReturn(List.of(accepted, failed, travelling));

        var result = service.get();

        assertEquals(1, result.jadwalHariIni().size());
        assertEquals(1, result.jumlahJadwalHariIni());
        assertEquals(3, result.jadwalHariIni().getFirst().jumlahSekolahTeralokasi());
        assertEquals(1, result.sedangDalamPerjalanan());
        assertEquals(50.0, result.tingkatKeberhasilanBulanIni());
        assertEquals(1, result.pengirimanGagalKedaluwarsaBulanIni());
        assertEquals(1, result.pengirimanGagalBulanIni());
        assertEquals(0, result.pengirimanKedaluwarsaBulanIni());
        assertEquals(6, result.porsiTerbuangBulanIni());
    }

    @Test
    void operatorSeesOnlyTodaySchedulesContainingOwnShipment() {
        ActorContext.set(new Actor("USR0009", "operator", "Operator", "OPERATOR_SEKOLAH", null, "SKL10"));
        LocalDate today = LocalDate.now(java.time.ZoneId.of("Asia/Jakarta"));
        Dapur kitchen = new Dapur(); kitchen.setId("DPR0001");
        JadwalDistribusi own = new JadwalDistribusi(); own.setId("JDL0001"); own.setDapur(kitchen); own.setTanggalDistribusi(today);
        JadwalDistribusi other = new JadwalDistribusi(); other.setId("JDL0002"); other.setDapur(kitchen); other.setTanggalDistribusi(today);
        when(schedules.findAllByOrderByTanggalDistribusiDesc()).thenReturn(List.of(own, other));
        when(shipments.findAll()).thenReturn(List.of(shipment(own, StatusPengiriman.DALAM_PERJALANAN, 10, null),
                shipment(other, StatusPengiriman.DITERIMA, 20, 20)));

        var result = service.get();

        assertEquals(1, result.jumlahJadwalHariIni());
        assertEquals("JDL0001", result.jadwalHariIni().getFirst().id());
    }

    private Pengiriman shipment(JadwalDistribusi schedule, StatusPengiriman status, int sent, Integer received) {
        Sekolah school = new Sekolah(); school.setId("SKL" + sent);
        Pengiriman shipment = new Pengiriman(); shipment.setJadwal(schedule); shipment.setSekolah(school);
        shipment.setStatus(status); shipment.setJumlahPorsiDikirim(sent); shipment.setJumlahPorsiDiterima(received);
        return shipment;
    }
}
