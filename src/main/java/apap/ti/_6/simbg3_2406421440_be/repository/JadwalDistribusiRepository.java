package apap.ti._6.simbg3_2406421440_be.repository;
import apap.ti._6.simbg3_2406421440_be.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
public interface JadwalDistribusiRepository extends JpaRepository<JadwalDistribusi,String> {
    boolean existsByDapur_IdAndTanggalDistribusiAndStatusNot(String dapurId, LocalDate tanggal, StatusJadwal status);
    java.util.List<JadwalDistribusi> findAllByOrderByTanggalDistribusiDesc();
}
