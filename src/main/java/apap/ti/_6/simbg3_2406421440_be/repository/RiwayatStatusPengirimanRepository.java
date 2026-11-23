package apap.ti._6.simbg3_2406421440_be.repository;
import apap.ti._6.simbg3_2406421440_be.model.RiwayatStatusPengiriman;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface RiwayatStatusPengirimanRepository extends JpaRepository<RiwayatStatusPengiriman,String> {
    List<RiwayatStatusPengiriman> findByPengiriman_IdOrderByTanggalPerubahanAsc(String pengirimanId);
}
