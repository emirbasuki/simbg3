package id.ac.ui.cs.apap.simbg3.repository;
import id.ac.ui.cs.apap.simbg3.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface PengirimanRepository extends JpaRepository<Pengiriman,String> {
    List<Pengiriman> findAllByOrderByJadwal_TanggalDistribusiDesc();
    List<Pengiriman> findByJadwal_IdOrderByCreatedAtAsc(String jadwalId);
    List<Pengiriman> findBySekolah_IdOrderByJadwal_TanggalDistribusiDesc(String sekolahId);
    boolean existsBySekolah_IdAndStatusIn(String sekolahId, Collection<StatusPengiriman> statuses);
    List<Pengiriman> findByJadwal_IdAndStatusNot(String jadwalId, StatusPengiriman excludedStatus);
    boolean existsByJadwal_IdAndStatusNot(String jadwalId, StatusPengiriman excludedStatus);
    boolean existsByJadwal_IdAndStatusIn(String jadwalId, Collection<StatusPengiriman> statuses);
    boolean existsByJadwal_IdAndSekolah_IdAndStatusNot(String jadwalId,String sekolahId,StatusPengiriman excludedStatus);
    List<Pengiriman> findByStatusOrderByBatasWaktuTibaAsc(StatusPengiriman status);
}

