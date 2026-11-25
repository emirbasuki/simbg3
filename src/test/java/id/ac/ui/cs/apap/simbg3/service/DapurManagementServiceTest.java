package id.ac.ui.cs.apap.simbg3.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import id.ac.ui.cs.apap.simbg3.api.ApiException;
import id.ac.ui.cs.apap.simbg3.client.Mbg4Notifier;
import id.ac.ui.cs.apap.simbg3.dto.DapurPayload;
import id.ac.ui.cs.apap.simbg3.model.*;
import id.ac.ui.cs.apap.simbg3.repository.*;
import id.ac.ui.cs.apap.simbg3.security.Actor;
import id.ac.ui.cs.apap.simbg3.security.ActorContext;
import java.util.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class DapurManagementServiceTest {
    private final DapurRepository kitchens = mock(DapurRepository.class);
    private final JadwalDistribusiRepository schedules = mock(JadwalDistribusiRepository.class);
    private final SekolahRepository schools = mock(SekolahRepository.class);
    private final PengirimanRepository shipments = mock(PengirimanRepository.class);
    private final Mbg4Notifier notifier = mock(Mbg4Notifier.class);
    private final DapurManagementService service = new DapurManagementService(kitchens, schedules, schools, shipments, notifier);
    @AfterEach void clearActor() { ActorContext.clear(); }

    @Test
    void listAndGetRespectKitchenScope() {
        Dapur own = kitchen("DPR0001"); Dapur other = kitchen("DPR0002");
        ActorContext.set(new Actor("head", "head", "Head", "KEPALA_SPPG", "DPR0001"));
        when(kitchens.findAll()).thenReturn(List.of(own, other));
        when(kitchens.findById("DPR0001")).thenReturn(Optional.of(own));
        when(kitchens.findById("DPR0002")).thenReturn(Optional.of(other));
        assertEquals(List.of("DPR0001"), service.all().stream().map(row -> row.id()).toList());
        assertEquals("DPR0001", service.get("DPR0001").id());
        assertEquals(HttpStatus.FORBIDDEN, assertThrows(ApiException.class, () -> service.get("DPR0002")).status());
    }

    @Test
    void adminCanCreateAndUpdateAndInvalidCapacityIsRejected() {
        ActorContext.set(admin());
        DapurPayload valid = payload(800);
        when(kitchens.existsById(any())).thenReturn(false);
        when(kitchens.save(any(Dapur.class))).thenAnswer(invocation -> invocation.getArgument(0));
        var created = service.create(valid);
        assertTrue(created.id().matches("DPR\\d{4}"));
        assertEquals("AKTIF", created.status());
        verify(notifier).notifyChanged(any());

        Dapur existing = kitchen("DPR0001");
        when(kitchens.findById("DPR0001")).thenReturn(Optional.of(existing));
        when(schedules.existsByDapur_IdAndStatusIn(eq("DPR0001"), anyList())).thenReturn(false);
        when(schools.findByDapur_Id("DPR0001")).thenReturn(List.of());
        assertEquals("DPR0001", service.update("DPR0001", payload(700)).id());
        assertEquals(700, existing.getKapasitasProduksiHarian());

        ApiException error = assertThrows(ApiException.class, () -> service.create(payload(100)));
        assertEquals(HttpStatus.BAD_REQUEST, error.status());
    }

    @Test
    void updateCannotReduceCapacityBelowActiveDemand() {
        ActorContext.set(admin());
        Dapur existing = kitchen("DPR0001");
        JadwalDistribusi schedule = new JadwalDistribusi(); schedule.setDapur(existing);
        schedule.setStatus(StatusJadwal.FINAL); schedule.setTotalPorsiTersedia(900);
        when(kitchens.findById("DPR0001")).thenReturn(Optional.of(existing));
        when(schedules.existsByDapur_IdAndStatusIn(eq("DPR0001"), anyList())).thenReturn(true);
        when(schedules.findAll()).thenReturn(List.of(schedule));
        when(schools.findByDapur_Id("DPR0001")).thenReturn(List.of());

        ApiException error = assertThrows(ApiException.class, () -> service.update("DPR0001", payload(800)));
        assertEquals(HttpStatus.CONFLICT, error.status());
    }

    @Test
    void deactivateRequiresNoActiveScheduleOrShipmentAndIsIdempotent() {
        ActorContext.set(admin());
        Dapur existing = kitchen("DPR0001");
        when(kitchens.findById("DPR0001")).thenReturn(Optional.of(existing));
        when(schedules.existsByDapur_IdAndStatusIn(eq("DPR0001"), anyList())).thenReturn(false);
        when(shipments.findAll()).thenReturn(List.of());
        when(kitchens.save(any(Dapur.class))).thenAnswer(invocation -> invocation.getArgument(0));
        assertEquals("NONAKTIF", service.deactivate("DPR0001").status());
        verify(notifier).notifyChanged(any());

        existing.setStatus("AKTIF");
        Pengiriman active = new Pengiriman(); active.setDapurId("DPR0001"); active.setStatus(StatusPengiriman.DALAM_PERJALANAN);
        when(shipments.findAll()).thenReturn(List.of(active));
        assertEquals(HttpStatus.CONFLICT, assertThrows(ApiException.class, () -> service.deactivate("DPR0001")).status());
    }

    private Actor admin() { return new Actor("a", "admin", "Admin", "ADMIN", null); }
    private Dapur kitchen(String id) { Dapur d=new Dapur(); d.setId(id); d.setNamaDapur(id); d.setStatus("AKTIF"); d.setKapasitasProduksiHarian(1000); return d; }
    private DapurPayload payload(int capacity) { return new DapurPayload("Dapur", "Alamat", "Wilayah", capacity, "PIC", "0812"); }
}
