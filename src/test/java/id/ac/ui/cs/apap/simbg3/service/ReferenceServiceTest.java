package id.ac.ui.cs.apap.simbg3.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import id.ac.ui.cs.apap.simbg3.api.ApiException;
import id.ac.ui.cs.apap.simbg3.model.Dapur;
import id.ac.ui.cs.apap.simbg3.model.Kurir;
import id.ac.ui.cs.apap.simbg3.repository.DapurRepository;
import id.ac.ui.cs.apap.simbg3.repository.KurirRepository;
import id.ac.ui.cs.apap.simbg3.security.Actor;
import id.ac.ui.cs.apap.simbg3.security.ActorContext;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class ReferenceServiceTest {
    private final DapurRepository kitchens = mock(DapurRepository.class);
    private final KurirRepository couriers = mock(KurirRepository.class);
    private final ReferenceService service = new ReferenceService(kitchens, couriers);
    @AfterEach void clearActor() { ActorContext.clear(); }

    @Test
    void kitchensAreScopedForKitchenRolesAndGlobalForAdmin() {
        Dapur own = kitchen("DPR0001"); Dapur other = kitchen("DPR0002");
        when(kitchens.findAll()).thenReturn(List.of(own, other));
        ActorContext.set(new Actor("p", "p", "Petugas", "PETUGAS_SPPG", "DPR0001"));
        assertEquals(List.of("DPR0001"), service.kitchens().stream().map(row -> row.id()).toList());
        ActorContext.set(new Actor("a", "a", "Admin", "ADMIN", null));
        assertEquals(2, service.kitchens().size());
    }

    @Test
    void kitchenDetailsCheckRoleAndExistence() {
        when(kitchens.findById("DPR0001")).thenReturn(Optional.of(kitchen("DPR0001")));
        when(kitchens.findById("DPR0002")).thenReturn(Optional.of(kitchen("DPR0002")));
        ActorContext.set(new Actor("p", "p", "Petugas", "PETUGAS_SPPG", "DPR0001"));
        assertEquals("DPR0001", service.kitchen("DPR0001").id());
        assertEquals(HttpStatus.FORBIDDEN, assertThrows(ApiException.class, () -> service.kitchen("DPR0002")).status());
        ActorContext.set(new Actor("admin", "admin", "Admin", "ADMIN", null));
        when(kitchens.findById("DPR0003")).thenReturn(Optional.empty());
        assertThrows(java.util.NoSuchElementException.class, () -> service.kitchen("DPR0003"));
    }

    @Test
    void mapsCourierReferenceData() {
        Kurir courier = new Kurir(); courier.setId("KR0001"); courier.setNama("Andi");
        courier.setTelepon("0812"); courier.setJenisKendaraan("PICKUP"); courier.setPlatNomor("B 1");
        when(couriers.findAll()).thenReturn(List.of(courier));
        assertEquals("PICKUP", service.couriers().getFirst().jenisKendaraan());
    }

    private Dapur kitchen(String id) { Dapur d=new Dapur(); d.setId(id); d.setNamaDapur(id); return d; }
}
