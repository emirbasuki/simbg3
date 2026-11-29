package id.ac.ui.cs.apap.simbg3.service;

import id.ac.ui.cs.apap.simbg3.model.Dapur;
import id.ac.ui.cs.apap.simbg3.model.Sekolah;
import id.ac.ui.cs.apap.simbg3.model.StatusSekolah;
import id.ac.ui.cs.apap.simbg3.repository.DapurRepository;
import id.ac.ui.cs.apap.simbg3.repository.SekolahRepository;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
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
    /** Batas sekolah per dapur dari seeder agar sebagian sekolah tetap belum ditugaskan untuk keperluan demo penugasan. */
    private static final int MAX_SCHOOLS_PER_KITCHEN = 6;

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
        distributeRemainingSchools();
    }

    /** Membagi sekolah aktif yang belum punya dapur secara bergilir ke dapur aktif selama kapasitas masih cukup. */
    private void distributeRemainingSchools() {
        List<Dapur> active = kitchens.findAll().stream().filter(k -> "AKTIF".equalsIgnoreCase(k.getStatus()))
                .sorted(Comparator.comparing(Dapur::getId)).toList();
        if (active.isEmpty()) return;
        List<Sekolah> all = schools.findAll().stream().sorted(Comparator.comparing(Sekolah::getId)).toList();
        Map<String, Integer> count = new HashMap<>();
        Map<String, Integer> load = new HashMap<>();
        for (Sekolah school : all) {
            if (school.getDapur() == null || school.getStatus() != StatusSekolah.AKTIF) continue;
            count.merge(school.getDapur().getId(), 1, Integer::sum);
            load.merge(school.getDapur().getId(), school.getKebutuhanPorsiHarian() == null ? 0 : school.getKebutuhanPorsiHarian(), Integer::sum);
        }
        int next = 0;
        for (Sekolah school : all) {
            if (school.getDapur() != null || school.getStatus() != StatusSekolah.AKTIF) continue;
            int need = dailyNeed(school.getJenjang());
            for (int offset = 0; offset < active.size(); offset++) {
                int index = (next + offset) % active.size();
                Dapur kitchen = active.get(index);
                int capacity = kitchen.getKapasitasProduksiHarian() == null ? 0 : kitchen.getKapasitasProduksiHarian();
                if (count.getOrDefault(kitchen.getId(), 0) >= MAX_SCHOOLS_PER_KITCHEN
                        || load.getOrDefault(kitchen.getId(), 0) + need > capacity) continue;
                school.setDapur(kitchen);
                school.setKebutuhanPorsiHarian(need);
                schools.save(school);
                count.merge(kitchen.getId(), 1, Integer::sum);
                load.merge(kitchen.getId(), need, Integer::sum);
                next = (index + 1) % active.size();
                break;
            }
        }
    }

    private int dailyNeed(String level) {
        if ("SMP".equals(level)) return 125;
        if ("SMA_SMK".equals(level)) return 150;
        return DEFAULT_DAILY_NEED;
    }
}
