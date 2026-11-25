package id.ac.ui.cs.apap.simbg3.school;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
public class SchoolSyncOnStartup implements ApplicationRunner {
    private final SekolahSyncService syncService;
    public SchoolSyncOnStartup(SekolahSyncService syncService) { this.syncService = syncService; }
    @Override public void run(ApplicationArguments args) { syncService.synchronize(true, false); }
}
