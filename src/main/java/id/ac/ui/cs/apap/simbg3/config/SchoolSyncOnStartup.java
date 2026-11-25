package id.ac.ui.cs.apap.simbg3.config;

import id.ac.ui.cs.apap.simbg3.service.SchoolSyncService;
import id.ac.ui.cs.apap.simbg3.service.InitialSchoolDistributionSeeder;
import id.ac.ui.cs.apap.simbg3.repository.SekolahRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(2)
public class SchoolSyncOnStartup implements ApplicationRunner {
    private final SchoolSyncService syncService;
    private final SekolahRepository schools;
    private final InitialSchoolDistributionSeeder distributionSeeder;
    public SchoolSyncOnStartup(SchoolSyncService syncService, SekolahRepository schools,
            InitialSchoolDistributionSeeder distributionSeeder) {
        this.syncService = syncService;
        this.schools = schools;
        this.distributionSeeder = distributionSeeder;
    }
    @Override public void run(ApplicationArguments args) {
        boolean firstSync = schools.count() == 0;
        var result = syncService.synchronize(true, false);
        if (firstSync && !Boolean.TRUE.equals(result.get("gagal"))) distributionSeeder.seedMissingAssignments();
    }
}
