package id.ac.ui.cs.apap.simbg3.repository;
import id.ac.ui.cs.apap.simbg3.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
public interface JadwalDistribusiRepository extends JpaRepository<JadwalDistribusi,String> {
    boolean existsByDapur_IdAndTanggalDistribusiAndStatusNot(String dapurId, LocalDate tanggal, StatusJadwal status);
    boolean existsByDapur_IdAndStatusIn(String dapurId, java.util.Collection<StatusJadwal> statuses);
    java.util.List<JadwalDistribusi> findAllByOrderByTanggalDistribusiDesc();
}

