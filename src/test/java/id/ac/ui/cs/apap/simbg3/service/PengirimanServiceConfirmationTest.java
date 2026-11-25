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
import id.ac.ui.cs.apap.simbg3.model.StatusJadwal;
import id.ac.ui.cs.apap.simbg3.repository.JadwalDistribusiRepository;
import id.ac.ui.cs.apap.simbg3.repository.KurirRepository;
import id.ac.ui.cs.apap.simbg3.repository.PengirimanRepository;
import id.ac.ui.cs.apap.simbg3.repository.RiwayatStatusPengirimanRepository;
import id.ac.ui.cs.apap.simbg3.security.Actor;
import id.ac.ui.cs.apap.simbg3.security.ActorContext;
import java.util.Optional;
import java.util.List;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;

class PengirimanServiceConfirmationTest {
    private final PengirimanRepository shipments = mock(PengirimanRepository.class);
    private final JadwalDistribusiRepository schedules = mock(JadwalDistribusiRepository.class);
    private final KurirRepository couriers = mock(KurirRepository.class);
    private final RiwayatStatusPengirimanRepository historyRepo = mock(RiwayatStatusPengirimanRepository.class);
    private final PengirimanService service = new PengirimanService(shipments, schedules, couriers, historyRepo);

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

    @Test
    void confirmationAtExactFourHourDeadlineIsAcceptedAndCompletesSchedule() {
        ActorContext.set(new Actor("USR0001", "operator", "Nadia", "OPERATOR_SEKOLAH", null, "SKL0001"));
        Pengiriman shipment = shipmentForLifecycle();
        when(shipments.findById("PGR0001")).thenReturn(Optional.of(shipment));
        when(shipments.findByJadwal_IdAndStatusNot("JDL0001", StatusPengiriman.DIBATALKAN))
                .thenReturn(List.of(shipment));
        OffsetDateTime receivedAt = OffsetDateTime.parse("2026-11-24T12:00:00+07:00");

        var result = service.confirm(new id.ac.ui.cs.apap.simbg3.dto.KonfirmasiPayload(
                "PGR0001", "abc123", receivedAt, "TERIMA", 100, "BAIK", null, null));

        assertEquals(StatusPengiriman.DITERIMA, result.status());
        assertEquals(100, shipment.getJumlahPorsiDiterima());
        assertEquals("Nadia", shipment.getNamaPenerimaSekolah());
        assertEquals(StatusJadwal.SELESAI, shipment.getJadwal().getStatus());
        ArgumentCaptor<id.ac.ui.cs.apap.simbg3.model.RiwayatStatusPengiriman> history =
                ArgumentCaptor.forClass(id.ac.ui.cs.apap.simbg3.model.RiwayatStatusPengiriman.class);
        org.mockito.Mockito.verify(historyRepo).save(history.capture());
        assertEquals(StatusPengiriman.DALAM_PERJALANAN, history.getValue().getStatusSebelumnya());
        assertEquals(StatusPengiriman.DITERIMA, history.getValue().getStatusBaru());
        assertEquals("USR0001", history.getValue().getDilakukanOleh());
    }

    @Test
    void confirmationAfterDeadlineBecomesExpiredRegardlessOfSubmittedType() {
        ActorContext.set(new Actor("USR0001", "operator", "Nadia", "OPERATOR_SEKOLAH", null, "SKL0001"));
        Pengiriman shipment = shipmentForLifecycle();
        when(shipments.findById("PGR0001")).thenReturn(Optional.of(shipment));
        OffsetDateTime afterDeadline = OffsetDateTime.parse("2026-11-24T12:01:00+07:00");

        var result = service.confirm(new id.ac.ui.cs.apap.simbg3.dto.KonfirmasiPayload(
                "PGR0001", "ABC123", afterDeadline, null, null, null, null, "terlambat"));

        assertEquals(StatusPengiriman.KEDALUWARSA, result.status());
        assertEquals(0, shipment.getJumlahPorsiDiterima());
        assertEquals("Nadia", shipment.getNamaPenerimaSekolah());
        org.mockito.Mockito.verify(historyRepo).save(org.mockito.ArgumentMatchers.argThat(history ->
                history.getStatusBaru() == StatusPengiriman.KEDALUWARSA
                        && history.getKeterangan().contains("241 menit")));
    }

    @Test
    void operatorMayRejectWithReasonAndBlankReasonIsInvalid(){
        ActorContext.set(new Actor("USR0001","operator","Nadia","OPERATOR_SEKOLAH",null,"SKL0001"));
        Pengiriman shipment=shipmentForLifecycle();
        when(shipments.findById("PGR0001")).thenReturn(Optional.of(shipment));
        assertThrows(IllegalArgumentException.class,()->service.confirm(new id.ac.ui.cs.apap.simbg3.dto.KonfirmasiPayload(
                "PGR0001","ABC123",OffsetDateTime.parse("2026-11-24T11:00:00+07:00"),"TOLAK",null,"BAIK","Nadia"," ")));

        when(shipments.findByJadwal_IdAndStatusNot("JDL0001",StatusPengiriman.DIBATALKAN)).thenReturn(List.of(shipment));
        var rejected=service.confirm(new id.ac.ui.cs.apap.simbg3.dto.KonfirmasiPayload(
                "PGR0001","ABC123",OffsetDateTime.parse("2026-11-24T11:00:00+07:00"),"TOLAK",null,"RUSAK","Nadia","kemasan rusak"));
        assertEquals(StatusPengiriman.DITOLAK,rejected.status());
        assertEquals(0,shipment.getJumlahPorsiDiterima());
        assertEquals(StatusJadwal.SELESAI,shipment.getJadwal().getStatus());
    }

    @Test
    void dispatchSetsDeadlineAndSixCharacterConfirmationCode() {
        ActorContext.set(new Actor("USR0002", "petugas", "Petugas", "PETUGAS_SPPG", "DPR0001", null));
        Pengiriman shipment = shipmentForLifecycle();
        shipment.setStatus(StatusPengiriman.DIJADWALKAN);
        shipment.getJadwal().setStatus(StatusJadwal.FINAL);
        when(shipments.findById("PGR0001")).thenReturn(Optional.of(shipment));
        Kurir courier = new Kurir(); courier.setId("KR0001"); courier.setNama("Budi");
        when(couriers.findById("KR0001")).thenReturn(Optional.of(courier));
        OffsetDateTime departure = OffsetDateTime.parse("2026-11-24T08:00:00+07:00");

        var result = service.dispatch("PGR0001", new id.ac.ui.cs.apap.simbg3.dto.KeberangkatanPayload("KR0001", departure));

        assertEquals(StatusPengiriman.DALAM_PERJALANAN, result.status());
        assertEquals(departure.plusMinutes(240), shipment.getBatasWaktuTiba());
        org.junit.jupiter.api.Assertions.assertTrue(shipment.getKodeKonfirmasi().matches("[A-Z0-9]{6}"));
        org.mockito.Mockito.verify(historyRepo).save(org.mockito.ArgumentMatchers.argThat(history ->
                history.getStatusBaru() == StatusPengiriman.DALAM_PERJALANAN));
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

    private Pengiriman shipmentForLifecycle() {
        Pengiriman shipment = shipment("SKL0001");
        shipment.setStatus(StatusPengiriman.DALAM_PERJALANAN);
        shipment.setWaktuBerangkat(OffsetDateTime.parse("2026-11-24T08:00:00+07:00"));
        shipment.setBatasWaktuTiba(OffsetDateTime.parse("2026-11-24T12:00:00+07:00"));
        shipment.setKodeKonfirmasi("ABC123");
        shipment.getJadwal().setTanggalDistribusi(LocalDate.of(2026, 11, 24));
        shipment.getJadwal().setStatus(StatusJadwal.FINAL);
        return shipment;
    }
}
