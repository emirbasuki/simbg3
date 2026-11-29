package id.ac.ui.cs.apap.simbg3.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import id.ac.ui.cs.apap.simbg3.model.Dapur;
import id.ac.ui.cs.apap.simbg3.model.Sekolah;
import id.ac.ui.cs.apap.simbg3.model.StatusSekolah;
import id.ac.ui.cs.apap.simbg3.repository.DapurRepository;
import id.ac.ui.cs.apap.simbg3.repository.SekolahRepository;
import java.util.*;
import org.junit.jupiter.api.Test;

class InitialSchoolDistributionSeederTest {
    @Test void assignsOnlyTheFiveConfiguredSchoolsThatAreActiveAndUnassigned() {
        SekolahRepository schools = mock(SekolahRepository.class);
        DapurRepository kitchens = mock(DapurRepository.class);
        Map<String, Sekolah> rows = new HashMap<>();
        for (int i=1;i<=5;i++) {
            Sekolah school = new Sekolah(); school.setId("SKL%04d".formatted(i));
            school.setNamaSekolah("Sekolah "+i); school.setStatus(StatusSekolah.AKTIF); rows.put(school.getId(),school);
            Dapur kitchen = new Dapur(); kitchen.setId("DPR%04d".formatted(i)); kitchen.setStatus("AKTIF");
            when(kitchens.findById(kitchen.getId())).thenReturn(Optional.of(kitchen));
        }
        Sekolah alreadyConfigured=rows.get("SKL0002");
        Dapur userChoice=new Dapur();userChoice.setId("DPR9999");alreadyConfigured.setDapur(userChoice);alreadyConfigured.setKebutuhanPorsiHarian(275);
        rows.get("SKL0003").setStatus(StatusSekolah.NONAKTIF);
        rows.remove("SKL0004");
        when(schools.findById(any())).thenAnswer(call -> Optional.ofNullable(rows.get(call.getArgument(0))));
        when(schools.save(any(Sekolah.class))).thenAnswer(call -> call.getArgument(0));

        new InitialSchoolDistributionSeeder(schools,kitchens).seedMissingAssignments();

        assertEquals("DPR0001",rows.get("SKL0001").getDapur().getId());
        assertEquals(100,rows.get("SKL0001").getKebutuhanPorsiHarian());
        assertSame(userChoice,alreadyConfigured.getDapur());
        assertEquals(275,alreadyConfigured.getKebutuhanPorsiHarian());
        assertNull(rows.get("SKL0003").getDapur());
        assertFalse(rows.containsKey("SKL0004"));
        verify(schools,times(2)).save(any(Sekolah.class));
    }

    @Test void distributesRemainingActiveSchoolsRoundRobinWithinCapacityAndSchoolLimit() {
        SekolahRepository schools = mock(SekolahRepository.class);
        DapurRepository kitchens = mock(DapurRepository.class);
        Dapur small = kitchen("DPR0001", 250); Dapur large = kitchen("DPR0002", 5000);
        Dapur inactive = kitchen("DPR0003", 5000); inactive.setStatus("NONAKTIF");
        when(kitchens.findAll()).thenReturn(List.of(large, inactive, small));
        when(schools.findById(any())).thenReturn(Optional.empty());
        List<Sekolah> rows = new ArrayList<>();
        String[] levels = {"SD", "SMP", "SMA_SMK", "SD", "SD", "SD", "SD", "SD", "SD", "SD", "SD", "SD", "SD", "SD", "SD"};
        for (int i = 0; i < levels.length; i++) rows.add(school("SKL%04d".formatted(100 + i), levels[i], StatusSekolah.AKTIF));
        Sekolah closed = school("SKL0999", "SD", StatusSekolah.NONAKTIF); rows.add(closed);
        Sekolah keep = school("SKL0050", "SD", StatusSekolah.AKTIF); keep.setDapur(small); keep.setKebutuhanPorsiHarian(100); rows.add(keep);
        Sekolah noNeed = school("SKL0051", "SD", StatusSekolah.AKTIF); noNeed.setDapur(large); rows.add(noNeed);
        when(schools.findAll()).thenReturn(rows);

        new InitialSchoolDistributionSeeder(schools, kitchens).seedMissingAssignments();

        assertEquals("DPR0001", rows.get(0).getDapur().getId());
        assertEquals(100, rows.get(0).getKebutuhanPorsiHarian());
        assertEquals("DPR0002", rows.get(1).getDapur().getId());
        assertEquals(125, rows.get(1).getKebutuhanPorsiHarian());
        assertEquals(150, rows.get(2).getKebutuhanPorsiHarian());
        assertNull(closed.getDapur());
        assertSame(small, keep.getDapur());
        long onSmall = rows.stream().filter(r -> r.getDapur() == small).count();
        long onLarge = rows.stream().filter(r -> r.getDapur() == large).count();
        assertEquals(2, onSmall);
        assertEquals(6, onLarge);
        assertTrue(rows.stream().anyMatch(r -> r.getStatus() == StatusSekolah.AKTIF && r.getDapur() == null));
        assertTrue(rows.stream().noneMatch(r -> r.getDapur() != null && "DPR0003".equals(r.getDapur().getId())));
    }

    @Test void skipsDistributionWhenNoActiveKitchenExists() {
        SekolahRepository schools = mock(SekolahRepository.class);
        DapurRepository kitchens = mock(DapurRepository.class);
        when(kitchens.findAll()).thenReturn(List.of());
        when(schools.findById(any())).thenReturn(Optional.empty());

        new InitialSchoolDistributionSeeder(schools, kitchens).seedMissingAssignments();

        verify(schools, never()).save(any(Sekolah.class));
    }

    @Test void treatsKitchenWithoutCapacityAsFull() {
        SekolahRepository schools = mock(SekolahRepository.class);
        DapurRepository kitchens = mock(DapurRepository.class);
        Dapur noCapacity = kitchen("DPR0001", 0); noCapacity.setKapasitasProduksiHarian(null);
        when(kitchens.findAll()).thenReturn(List.of(noCapacity));
        when(schools.findById(any())).thenReturn(Optional.empty());
        Sekolah row = school("SKL0100", null, StatusSekolah.AKTIF);
        when(schools.findAll()).thenReturn(List.of(row));

        new InitialSchoolDistributionSeeder(schools, kitchens).seedMissingAssignments();

        assertNull(row.getDapur());
    }

    private Dapur kitchen(String id, int capacity) {
        Dapur kitchen = new Dapur(); kitchen.setId(id); kitchen.setStatus("AKTIF"); kitchen.setKapasitasProduksiHarian(capacity);
        return kitchen;
    }

    private Sekolah school(String id, String level, StatusSekolah status) {
        Sekolah school = new Sekolah(); school.setId(id); school.setJenjang(level); school.setStatus(status);
        return school;
    }
}
