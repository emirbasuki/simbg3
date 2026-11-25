package id.ac.ui.cs.apap.simbg3.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import id.ac.ui.cs.apap.simbg3.dto.UpdateSekolahPayload;
import id.ac.ui.cs.apap.simbg3.dto.SekolahView;
import id.ac.ui.cs.apap.simbg3.model.*;
import id.ac.ui.cs.apap.simbg3.repository.*;
import id.ac.ui.cs.apap.simbg3.security.Actor;
import id.ac.ui.cs.apap.simbg3.security.ActorContext;
import java.util.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import id.ac.ui.cs.apap.simbg3.api.ApiException;

class SekolahServiceTest {
    private final SekolahRepository schools = mock(SekolahRepository.class);
    private final DapurRepository kitchens = mock(DapurRepository.class);
    private final PengirimanRepository shipments = mock(PengirimanRepository.class);
    private final RiwayatStatusPengirimanRepository histories = mock(RiwayatStatusPengirimanRepository.class);
    private final SekolahService service = new SekolahService(schools, kitchens, shipments, histories);

    @AfterEach void clearActor() { ActorContext.clear(); }

    @Test
    void kepalaSeesOnlySchoolsAssignedToItsKitchen() {
        Dapur own = kitchen("DPR0001"); Dapur other = kitchen("DPR0002");
        Sekolah first = school("SKL0001", own); Sekolah second = school("SKL0002", other);
        Sekolah unassigned = school("SKL0003", null);
        ActorContext.set(new Actor("u", "kepala", "Kepala", "KEPALA_SPPG", "DPR0001"));
        when(schools.findAll()).thenReturn(List.of(first, second, unassigned));

        var result = service.findAll();

        assertEquals(List.of("SKL0001"), result.stream().map(row -> row.id()).toList());
    }

    @Test
    void detailIncludesRecipientSummaryAndHistory() {
        ActorContext.set(new Actor("admin", "admin", "Admin", "ADMIN", null));
        Sekolah school = school("SKL0001", kitchen("DPR0001"));
        when(schools.findById("SKL0001")).thenReturn(Optional.of(school));
        when(shipments.findBySekolah_IdOrderByJadwal_TanggalDistribusiDesc("SKL0001")).thenReturn(List.of());

        var detail = service.findById("SKL0001", Map.of("penerimaAktif", 90), true);

        assertEquals(90, detail.penerimaAktifMbg2());
        assertEquals(10, detail.penerimaAktifTersedia());
        assertTrue(detail.rekapPenerimaTersedia());
        assertFalse(detail.peringatanKebutuhanNegatif());
        var overNeed = service.findById("SKL0001", Map.of("jumlah", 120), true);
        assertEquals(-20, overNeed.selisihKebutuhan());
        assertTrue(overNeed.peringatanKebutuhanNegatif());
        var invalidSummary=service.findById("SKL0001", Map.of("jumlah","unknown"), true);
        assertEquals(0,invalidSummary.penerimaAktifMbg2());
    }

    @Test
    void assignmentUpdatesSchoolWhenAdminSelectsActiveKitchen() {
        ActorContext.set(new Actor("admin", "admin", "Admin", "ADMIN", null));
        Sekolah school = school("SKL0001", kitchen("DPR0001"));
        Dapur target = kitchen("DPR0002");
        when(schools.findById("SKL0001")).thenReturn(Optional.of(school));
        when(kitchens.findById("DPR0002")).thenReturn(Optional.of(target));
        when(shipments.existsBySekolah_IdAndStatusIn(eq("SKL0001"), anyList())).thenReturn(false);
        when(schools.save(any(Sekolah.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var updated = service.updateAssignment(new UpdateSekolahPayload("SKL0001", "DPR0002", 120, "Nina", "0812"));

        assertEquals("DPR0002", updated.dapur().id());
        assertEquals(120, updated.kebutuhanPorsiHarian());
        assertEquals("Nina", updated.namaKontak());
    }

    @Test
    void kepalaCanAssignPreviouslyUnassignedSchoolToItsKitchen() {
        ActorContext.set(new Actor("head", "head", "Head", "KEPALA_SPPG", "DPR0001"));
        Sekolah unassigned = school("SKL0002", null);
        Dapur own = kitchen("DPR0001");
        when(schools.findById("SKL0002")).thenReturn(Optional.of(unassigned));
        when(kitchens.findById("DPR0001")).thenReturn(Optional.of(own));
        when(schools.save(any(Sekolah.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var updated = service.updateAssignment(new UpdateSekolahPayload("SKL0002", "DPR0001", 100, "PIC", "0812"));

        assertEquals("DPR0001", updated.dapur().id());
    }

    @Test
    void rejectsHeadAssignmentOutsideOwnKitchenAndRejectsInactiveSchool() {
        ActorContext.set(new Actor("head", "head", "Head", "KEPALA_SPPG", "DPR0001"));
        Sekolah assigned = school("SKL0001", kitchen("DPR0002"));
        when(schools.findById("SKL0001")).thenReturn(Optional.of(assigned));
        ApiException forbidden = assertThrows(ApiException.class, () -> service.updateAssignment(
                new UpdateSekolahPayload("SKL0001", "DPR0001", 100, "A", "B")));
        assertEquals(HttpStatus.FORBIDDEN, forbidden.status());

        ActorContext.set(new Actor("admin", "admin", "Admin", "ADMIN", null));
        assigned.setStatus(StatusSekolah.NONAKTIF);
        ApiException conflict = assertThrows(ApiException.class, () -> service.updateAssignment(
                new UpdateSekolahPayload("SKL0001", "DPR0001", 100, "A", "B")));
        assertEquals(HttpStatus.CONFLICT, conflict.status());
    }

    @Test
    void rejectsCapacityAboveKitchenAndAssignmentDuringActiveShipment() {
        ActorContext.set(new Actor("admin", "admin", "Admin", "ADMIN", null));
        Sekolah school = school("SKL0001", kitchen("DPR0001"));
        when(schools.findById("SKL0001")).thenReturn(Optional.of(school));
        Dapur kitchen = kitchen("DPR0002"); kitchen.setKapasitasProduksiHarian(99);
        when(kitchens.findById("DPR0002")).thenReturn(Optional.of(kitchen));
        ApiException tooLarge = assertThrows(ApiException.class, () -> service.updateAssignment(
                new UpdateSekolahPayload("SKL0001", "DPR0002", 100, "A", "B")));
        assertEquals(HttpStatus.BAD_REQUEST, tooLarge.status());

        kitchen.setKapasitasProduksiHarian(500);
        when(shipments.existsBySekolah_IdAndStatusIn(eq("SKL0001"), anyList())).thenReturn(true);
        ApiException active = assertThrows(ApiException.class, () -> service.updateAssignment(
                new UpdateSekolahPayload("SKL0001", "DPR0002", 100, "A", "B")));
        assertEquals(HttpStatus.CONFLICT, active.status());
    }

    @Test
    void upsertFromMasterNormalizesStatusAndPreservesExistingAssignment() {
        Sekolah school = school("SKL0001", kitchen("DPR0001"));
        when(schools.findById("SKL0001")).thenReturn(Optional.of(school));
        when(schools.save(any(Sekolah.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var updated = service.upsertFromMbg2("SKL0001", "12345678", "Sekolah", "SMA_SMK",
                "Alamat", "NONAKTIF", "OP1", null);

        assertEquals(StatusSekolah.NONAKTIF, updated.status());
        assertEquals("DPR0001", updated.dapur().id());
        assertEquals("Sekolah", updated.namaSekolah());
    }

    @Test
    void operatorScopeUsesSchoolIdOrOperatorIdAndUpsertCreatesReplica() {
        Sekolah assigned=school("SKL0001",null);assigned.setOperatorSekolahId("USR0001");
        when(schools.findAll()).thenReturn(List.of(assigned,school("SKL0002",null)));
        ActorContext.set(new Actor("USR0001","operator","Operator","OPERATOR_SEKOLAH",null,null));
        assertEquals(List.of("SKL0001"),service.findAll().stream().map(SekolahView::id).toList());

        when(schools.findById("SKL0003")).thenReturn(Optional.empty());
        when(schools.save(any(Sekolah.class))).thenAnswer(call->call.getArgument(0));
        var created=service.upsertFromMbg2("SKL0003","12345678","Sekolah Baru","SD","Alamat","AKTIF","USR0002",null);
        assertEquals("SKL0003",created.id());
        assertEquals(StatusSekolah.AKTIF,created.status());
    }

    @Test
    void simpleDetailAndMissingReferencesUseExpectedResults(){
        ActorContext.set(new Actor("admin","admin","Admin","ADMIN",null));
        Sekolah school=school("SKL0001",null);
        when(schools.findById("SKL0001")).thenReturn(Optional.of(school));
        when(schools.findById("SKL4040")).thenReturn(Optional.empty());
        when(shipments.findBySekolah_IdOrderByJadwal_TanggalDistribusiDesc("SKL0001")).thenReturn(List.of());
        assertEquals("SKL0001",service.findById("SKL0001").id());
        assertEquals(HttpStatus.NOT_FOUND,assertThrows(ApiException.class,()->service.requireSchool("SKL4040")).status());
        assertEquals(HttpStatus.NOT_FOUND,assertThrows(ApiException.class,()->service.updateAssignment(
                new UpdateSekolahPayload("SKL0001","DPR4040",100,"PIC","0812"))).status());

        Dapur inactive=kitchen("DPR0002");inactive.setStatus("NONAKTIF");
        when(kitchens.findById("DPR0002")).thenReturn(Optional.of(inactive));
        assertEquals(HttpStatus.CONFLICT,assertThrows(ApiException.class,()->service.updateAssignment(
                new UpdateSekolahPayload("SKL0001","DPR0002",100,"PIC","0812"))).status());
    }

    private Dapur kitchen(String id) { Dapur d=new Dapur(); d.setId(id); d.setNamaDapur(id); d.setStatus("AKTIF"); d.setKapasitasProduksiHarian(500); return d; }
    private Sekolah school(String id, Dapur dapur) { Sekolah s=new Sekolah(); s.setId(id); s.setNamaSekolah(id); s.setDapur(dapur); s.setStatus(StatusSekolah.AKTIF); s.setKebutuhanPorsiHarian(100); return s; }
}
