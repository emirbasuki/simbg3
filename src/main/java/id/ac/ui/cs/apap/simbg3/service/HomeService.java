package id.ac.ui.cs.apap.simbg3.service;

import id.ac.ui.cs.apap.simbg3.dto.HomeView;
import id.ac.ui.cs.apap.simbg3.dto.JadwalListItemView;
import id.ac.ui.cs.apap.simbg3.model.Pengiriman;
import id.ac.ui.cs.apap.simbg3.model.StatusJadwal;
import id.ac.ui.cs.apap.simbg3.model.StatusPengiriman;
import id.ac.ui.cs.apap.simbg3.repository.JadwalDistribusiRepository;
import id.ac.ui.cs.apap.simbg3.repository.PengirimanRepository;
import id.ac.ui.cs.apap.simbg3.security.ActorContext;
import id.ac.ui.cs.apap.simbg3.security.DataScope;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class HomeService {
    private static final ZoneId JAKARTA = ZoneId.of("Asia/Jakarta");
    private final JadwalDistribusiRepository schedules;
    private final PengirimanRepository shipments;

    public HomeService(JadwalDistribusiRepository schedules, PengirimanRepository shipments) {
        this.schedules = schedules;
        this.shipments = shipments;
    }

    @Transactional(readOnly = true)
    public HomeView get() {
        var actor = ActorContext.require();
        LocalDate today = LocalDate.now(JAKARTA);
        LocalDate firstDay = today.withDayOfMonth(1);
        List<Pengiriman> all = shipments.findAll().stream().filter(row -> DataScope.canAccessShipment(actor, row)).toList();
        List<JadwalListItemView> todaySchedules = schedules.findAllByOrderByTanggalDistribusiDesc().stream()
                .filter(row -> row.getTanggalDistribusi().equals(today) && row.getStatus() != StatusJadwal.DIBATALKAN
                        && (DataScope.canAccessSchedule(actor, row) || hasOwnShipment(actor.role(), all, row.getId())))
                .map(row -> JadwalListItemView.from(row, (int) all.stream().filter(s -> s.getJadwal().getId().equals(row.getId())).count()))
                .toList();
        List<Pengiriman> month = all.stream().filter(row -> !row.getJadwal().getTanggalDistribusi().isBefore(firstDay)
                && !row.getJadwal().getTanggalDistribusi().isAfter(today)).toList();
        long finalCount = month.stream().filter(row -> isFinal(row.getStatus())).count();
        long successCount = month.stream().filter(row -> row.getStatus() == StatusPengiriman.DITERIMA
                || row.getStatus() == StatusPengiriman.DITERIMA_SEBAGIAN).count();
        long failed = month.stream().filter(row -> row.getStatus() == StatusPengiriman.GAGAL).count();
        long expired = month.stream().filter(row -> row.getStatus() == StatusPengiriman.KEDALUWARSA).count();
        int wasted = month.stream().filter(row -> isFinal(row.getStatus())).mapToInt(row -> Math.max(0,
                value(row.getJumlahPorsiDikirim()) - (row.getStatus() == StatusPengiriman.GAGAL || row.getStatus() == StatusPengiriman.KEDALUWARSA
                        || row.getStatus() == StatusPengiriman.DITOLAK ? 0 : value(row.getJumlahPorsiDiterima())))).sum();
        double successRate = finalCount == 0 ? 0.0 : successCount * 100.0 / finalCount;
        long enroute = all.stream().filter(row -> row.getStatus() == StatusPengiriman.DALAM_PERJALANAN).count();
        return new HomeView(todaySchedules, todaySchedules.size(), enroute, successRate, failed, expired,
                failed + expired, wasted);
    }

    /** Operator sekolah tidak terikat dapur; jadwal terlihat bila memuat pengiriman untuk sekolahnya. */
    private boolean hasOwnShipment(String role, List<Pengiriman> own, String scheduleId) {
        return "OPERATOR_SEKOLAH".equals(role) && own.stream().anyMatch(s -> s.getJadwal().getId().equals(scheduleId));
    }

    private boolean isFinal(StatusPengiriman status) {
        return status == StatusPengiriman.DITERIMA || status == StatusPengiriman.DITERIMA_SEBAGIAN
                || status == StatusPengiriman.DITOLAK || status == StatusPengiriman.GAGAL
                || status == StatusPengiriman.KEDALUWARSA;
    }
    private int value(Integer value) { return value == null ? 0 : value; }
}
