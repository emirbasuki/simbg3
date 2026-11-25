package id.ac.ui.cs.apap.simbg3.repository;
import id.ac.ui.cs.apap.simbg3.model.Sekolah;
import org.springframework.data.jpa.repository.JpaRepository;
import id.ac.ui.cs.apap.simbg3.model.StatusSekolah;
import java.util.List;
public interface SekolahRepository extends JpaRepository<Sekolah,String> {
    boolean existsByNpsn(String npsn);
    boolean existsByNpsnAndIdNot(String npsn, String id);
    List<Sekolah> findByDapur_IdAndStatus(String dapurId, StatusSekolah status);
    List<Sekolah> findByDapur_Id(String dapurId);
}

