package id.ac.ui.cs.apap.simbg3.config;
import static org.mockito.Mockito.*;
import id.ac.ui.cs.apap.simbg3.service.SchoolSyncService;
import org.junit.jupiter.api.Test;
class SchoolSyncOnStartupTest {
 @Test void runsInitialSchoolSynchronization() throws Exception {
  SchoolSyncService sync=mock(SchoolSyncService.class);
  new SchoolSyncOnStartup(sync).run(null);
  verify(sync).synchronize(true,false);
 }
}
