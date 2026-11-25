package id.ac.ui.cs.apap.simbg3.service;

import id.ac.ui.cs.apap.simbg3.model.Dapur;
import id.ac.ui.cs.apap.simbg3.model.Sekolah;
import id.ac.ui.cs.apap.simbg3.model.StatusSekolah;
import id.ac.ui.cs.apap.simbg3.repository.DapurRepository;
import id.ac.ui.cs.apap.simbg3.repository.SekolahRepository;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Applies the agreed demo mapping once, after the first successful MBG2 replica sync. */
@Service
public class InitialSchoolDistributionSeeder {
    private static final Map<String, String> INITIAL_ASSIGNMENTS = Map.of(
            "SKL0001", "DPR0001", "SKL0002", "DPR0002", "SKL0003", "DPR0003",
            "SKL0004", "DPR0004", "SKL0005", "DPR0005");
    private static final int DEFAULT_DAILY_NEED = 100;

    private final SekolahRepository schools;
    private final DapurRepository kitchens;

    public InitialSchoolDistributionSeeder(SekolahRepository schools, DapurRepository kitchens) {
        this.schools = schools;
        this.kitchens = kitchens;
    }

    @Transactional
    public void seedMissingAssignments() {
        for (var assignment : INITIAL_ASSIGNMENTS.entrySet()) {
            Sekolah school = schools.findById(assignment.getKey()).orElse(null);
            if (school == null || school.getStatus() != StatusSekolah.AKTIF || school.getDapur() != null) continue;
            Dapur kitchen = kitchens.findById(assignment.getValue()).orElse(null);
            if (kitchen == null || !"AKTIF".equalsIgnoreCase(kitchen.getStatus())) continue;
            school.setDapur(kitchen);
            school.setKebutuhanPorsiHarian(DEFAULT_DAILY_NEED);
            schools.save(school);
        }
    }
}
