package id.ac.ui.cs.apap.simbg3.service;

import id.ac.ui.cs.apap.simbg3.api.ApiException;
import id.ac.ui.cs.apap.simbg3.dto.AuditTrailItemView;
import id.ac.ui.cs.apap.simbg3.dto.AuditTrailPageView;
import id.ac.ui.cs.apap.simbg3.model.Pengiriman;
import id.ac.ui.cs.apap.simbg3.model.RiwayatStatusPengiriman;
import id.ac.ui.cs.apap.simbg3.repository.RiwayatStatusPengirimanRepository;
import id.ac.ui.cs.apap.simbg3.security.Actor;
import id.ac.ui.cs.apap.simbg3.security.ActorContext;
import id.ac.ui.cs.apap.simbg3.security.DataScope;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditTrailService {
    private final RiwayatStatusPengirimanRepository repository;

    public AuditTrailService(RiwayatStatusPengirimanRepository repository) { this.repository = repository; }

    @Transactional(readOnly = true)
    public AuditTrailPageView search(String shipmentId, String newStatus, String actorId, String source,
            LocalDate from, LocalDate to, int page, int size) {
        if (page < 0 || size < 1 || size > 100) throw new ApiException(HttpStatus.BAD_REQUEST, "page harus >= 0 dan size harus 1 sampai 100");
        if (from != null && to != null && from.isAfter(to)) throw new ApiException(HttpStatus.BAD_REQUEST, "Parameter dari tidak boleh setelah sampai");
        Actor actor = ActorContext.require();
        List<AuditTrailItemView> filtered = repository.findAll().stream()
                .filter(history -> DataScope.canAccessShipment(actor, history.getPengiriman()))
                .filter(history -> shipmentId == null || shipmentId.equals(history.getPengiriman().getId()))
                .filter(history -> newStatus == null || newStatus.equalsIgnoreCase(history.getStatusBaru().name()))
                .filter(history -> actorId == null || actorId.equals(history.getDilakukanOleh()))
                .filter(history -> source == null || source.equalsIgnoreCase(history.getSumber()))
                .filter(history -> from == null || !history.getTanggalPerubahan().toLocalDate().isBefore(from))
                .filter(history -> to == null || !history.getTanggalPerubahan().toLocalDate().isAfter(to))
                .sorted(Comparator.comparing(RiwayatStatusPengiriman::getTanggalPerubahan).reversed())
                .map(this::toView).toList();
        int start = (int) Math.min((long) page * size, filtered.size());
        int end = Math.min(start + size, filtered.size());
        return new AuditTrailPageView(filtered.subList(start, end), page, size, filtered.size());
    }

    private AuditTrailItemView toView(RiwayatStatusPengiriman row) {
        Pengiriman shipment = row.getPengiriman();
        String kitchen = shipment.getNamaDapur() != null ? shipment.getNamaDapur() : shipment.getJadwal().getDapur().getNamaDapur();
        return new AuditTrailItemView(row.getId(), shipment.getId(), shipment.getSekolah().getNamaSekolah(), kitchen,
                row.getStatusSebelumnya(), row.getStatusBaru(), row.getTanggalPerubahan(), row.getKeterangan(),
                row.getDilakukanOleh(), row.getNamaPelaku(), row.getRolePengubah(), row.getSumber());
    }
}
