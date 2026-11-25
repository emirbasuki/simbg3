package id.ac.ui.cs.apap.simbg3.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import id.ac.ui.cs.apap.simbg3.model.*;
import id.ac.ui.cs.apap.simbg3.repository.*;
import id.ac.ui.cs.apap.simbg3.security.Actor;
import id.ac.ui.cs.apap.simbg3.security.ActorContext;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class PengirimanServiceTest {
    private final PengirimanRepository shipments=mock(PengirimanRepository.class);
    private final JadwalDistribusiRepository schedules=mock(JadwalDistribusiRepository.class);
    private final KurirRepository couriers=mock(KurirRepository.class);
    private final RiwayatStatusPengirimanRepository histories=mock(RiwayatStatusPengirimanRepository.class);
    private final PengirimanService service=new PengirimanService(shipments,schedules,couriers,histories);

    @AfterEach void clearActor(){ActorContext.clear();}

    @Test
    void listDetailMutationAndWaitingViewsUseTheActorScope(){
        ActorContext.set(new Actor("admin","admin","Admin","ADMIN",null));
        Pengiriman shipment=shipment(StatusPengiriman.DALAM_PERJALANAN);
        when(shipments.findAllByOrderByJadwal_TanggalDistribusiDesc()).thenReturn(List.of(shipment));
        when(shipments.findByStatusOrderByBatasWaktuTibaAsc(StatusPengiriman.DALAM_PERJALANAN)).thenReturn(List.of(shipment));
        when(shipments.findById("PGR0001")).thenReturn(Optional.of(shipment));
        when(histories.findByPengiriman_IdOrderByTanggalPerubahanAsc("PGR0001")).thenReturn(List.of());

        assertEquals("PGR0001",service.all().getFirst().id());
        assertEquals("PGR0001",service.waiting().getFirst().id());
        assertEquals("PGR0001",service.get("PGR0001").id());
        assertEquals("PGR0001",service.getMutationView("PGR0001").id());
    }

    @Test
    void failCompletesScheduleWhenNoOtherShipmentIsPending(){
        ActorContext.set(new Actor("petugas","petugas","Petugas","PETUGAS_SPPG","DPR0001"));
        Pengiriman shipment=shipment(StatusPengiriman.DALAM_PERJALANAN);
        when(shipments.findById("PGR0001")).thenReturn(Optional.of(shipment));
        when(shipments.findByJadwal_IdAndStatusNot("JDL0001",StatusPengiriman.DIBATALKAN)).thenReturn(List.of(shipment));
        when(histories.existsById(any())).thenReturn(false);
        when(histories.findByPengiriman_IdOrderByTanggalPerubahanAsc("PGR0001")).thenReturn(List.of());

        var result=service.fail("PGR0001","kendaraan rusak");

        assertEquals(StatusPengiriman.GAGAL,shipment.getStatus());
        assertEquals(0,shipment.getJumlahPorsiDiterima());
        assertEquals("kendaraan rusak",shipment.getCatatanPenerimaan());
        assertEquals(StatusJadwal.SELESAI,shipment.getJadwal().getStatus());
        assertEquals("PGR0001",result.id());
        verify(histories).save(any(RiwayatStatusPengiriman.class));
    }

    @Test
    void failRejectsInvalidStateAndBlankReason(){
        ActorContext.set(new Actor("admin","admin","Admin","ADMIN",null));
        Pengiriman shipment=shipment(StatusPengiriman.DIJADWALKAN);
        when(shipments.findById("PGR0001")).thenReturn(Optional.of(shipment));
        assertThrows(IllegalStateException.class,()->service.fail("PGR0001","alasan"));
        shipment.setStatus(StatusPengiriman.DALAM_PERJALANAN);
        assertThrows(IllegalArgumentException.class,()->service.fail("PGR0001"," "));
    }

    private Pengiriman shipment(StatusPengiriman status){
        Dapur kitchen=new Dapur();kitchen.setId("DPR0001");kitchen.setNamaDapur("Dapur");
        JadwalDistribusi schedule=new JadwalDistribusi();schedule.setId("JDL0001");schedule.setDapur(kitchen);
        schedule.setTanggalDistribusi(LocalDate.now());schedule.setStatus(StatusJadwal.FINAL);
        Sekolah school=new Sekolah();school.setId("SKL0001");school.setNamaSekolah("Sekolah");school.setStatus(StatusSekolah.AKTIF);
        Pengiriman shipment=new Pengiriman();shipment.setId("PGR0001");shipment.setJadwal(schedule);shipment.setSekolah(school);
        shipment.setStatus(status);shipment.setJumlahPorsiDikirim(100);shipment.setKebutuhanPorsi(100);
        shipment.setWaktuBerangkat(OffsetDateTime.now());return shipment;
    }
}
