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
}
