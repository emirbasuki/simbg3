package id.ac.ui.cs.apap.simbg3.config;
import static org.mockito.Mockito.*;
import id.ac.ui.cs.apap.simbg3.service.SchoolSyncService;
import id.ac.ui.cs.apap.simbg3.service.InitialSchoolDistributionSeeder;
import id.ac.ui.cs.apap.simbg3.repository.SekolahRepository;
import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.when;
class SchoolSyncOnStartupTest {
 @Test void runsInitialSchoolSynchronizationAndSeedsOnlyAfterSuccessfulFirstSync() throws Exception {
  SchoolSyncService sync=mock(SchoolSyncService.class);
  SekolahRepository schools=mock(SekolahRepository.class);
  InitialSchoolDistributionSeeder seeder=mock(InitialSchoolDistributionSeeder.class);
  when(schools.count()).thenReturn(0L);
  when(sync.synchronize(true,false)).thenReturn(java.util.Map.of("jumlahDitambahkan",5));
  new SchoolSyncOnStartup(sync,schools,seeder).run(null);
  verify(sync).synchronize(true,false);
  verify(seeder).seedMissingAssignments();
 }
}
