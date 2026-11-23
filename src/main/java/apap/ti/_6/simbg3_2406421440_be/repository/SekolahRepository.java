package apap.ti._6.simbg3_2406421440_be.repository;
import apap.ti._6.simbg3_2406421440_be.model.Sekolah;
import org.springframework.data.jpa.repository.JpaRepository;
import apap.ti._6.simbg3_2406421440_be.model.StatusSekolah;
import java.util.List;
public interface SekolahRepository extends JpaRepository<Sekolah,String> {
    boolean existsByNpsn(String npsn);
    boolean existsByNpsnAndIdNot(String npsn, String id);
    List<Sekolah> findByDapur_IdAndStatus(String dapurId, StatusSekolah status);
}
