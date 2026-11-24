package id.ac.ui.cs.apap.simbg3.config;

import id.ac.ui.cs.apap.simbg3.service.SchoolSyncService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
public class SchoolSyncOnStartup implements ApplicationRunner {
    private final SchoolSyncService syncService;
    public SchoolSyncOnStartup(SchoolSyncService syncService) { this.syncService = syncService; }
    @Override public void run(ApplicationArguments args) { syncService.synchronize(true, false); }
}
