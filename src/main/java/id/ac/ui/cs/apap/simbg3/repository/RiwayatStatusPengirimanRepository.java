package id.ac.ui.cs.apap.simbg3.repository;
import id.ac.ui.cs.apap.simbg3.model.RiwayatStatusPengiriman;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface RiwayatStatusPengirimanRepository extends JpaRepository<RiwayatStatusPengiriman,String> {
    List<RiwayatStatusPengiriman> findByPengiriman_IdOrderByTanggalPerubahanAsc(String pengirimanId);
}

