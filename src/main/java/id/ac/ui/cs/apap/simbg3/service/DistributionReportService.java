package id.ac.ui.cs.apap.simbg3.service;

import id.ac.ui.cs.apap.simbg3.api.ApiException;
import id.ac.ui.cs.apap.simbg3.dto.BeritaAcaraView;
import id.ac.ui.cs.apap.simbg3.dto.DistributionItemView;
import id.ac.ui.cs.apap.simbg3.dto.RealizationReportView;
import id.ac.ui.cs.apap.simbg3.dto.SchoolRealizationView;
import id.ac.ui.cs.apap.simbg3.model.JadwalDistribusi;
import id.ac.ui.cs.apap.simbg3.model.Pengiriman;
import id.ac.ui.cs.apap.simbg3.model.StatusJadwal;
import id.ac.ui.cs.apap.simbg3.model.StatusPengiriman;
import id.ac.ui.cs.apap.simbg3.repository.JadwalDistribusiRepository;
import id.ac.ui.cs.apap.simbg3.repository.PengirimanRepository;
import id.ac.ui.cs.apap.simbg3.security.Actor;
import id.ac.ui.cs.apap.simbg3.security.ActorContext;
import id.ac.ui.cs.apap.simbg3.security.DataScope;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DistributionReportService {
    private static final List<StatusPengiriman> FINAL_STATUSES = List.of(StatusPengiriman.DITERIMA,
            StatusPengiriman.DITERIMA_SEBAGIAN, StatusPengiriman.DITOLAK, StatusPengiriman.GAGAL,
            StatusPengiriman.KEDALUWARSA);
    private final JadwalDistribusiRepository schedules;
    private final PengirimanRepository shipments;

    public DistributionReportService(JadwalDistribusiRepository schedules, PengirimanRepository shipments) {
        this.schedules = schedules;
        this.shipments = shipments;
    }

    @Transactional(readOnly = true)
    public BeritaAcaraView beritaAcara(String scheduleId) {
        JadwalDistribusi schedule = schedules.findById(scheduleId)
                .orElseThrow(() -> new NoSuchElementException("Jadwal tidak ditemukan"));
        Actor actor = ActorContext.require();
        DataScope.requireSchedule(actor, schedule);
        if (schedule.getStatus() != StatusJadwal.SELESAI) {
            throw new ApiException(HttpStatus.CONFLICT, "Berita acara hanya tersedia untuk jadwal SELESAI");
        }
        List<Pengiriman> rows = shipments.findByJadwal_IdOrderByCreatedAtAsc(scheduleId).stream()
                .filter(row -> row.getStatus() != StatusPengiriman.DIBATALKAN).toList();
        List<DistributionItemView> items = rows.stream().map(this::distributionItem).toList();
        int sent = items.stream().mapToInt(item -> value(item.jumlahPorsiDikirim())).sum();
        int received = items.stream().mapToInt(item -> value(item.jumlahPorsiDiterima())).sum();
        int wasted = items.stream().mapToInt(DistributionItemView::porsiTerbuang).sum();
        return new BeritaAcaraView(schedule.getId(), schedule.getTanggalDistribusi(), schedule.getDapur().getId(),
                schedule.getDapur().getNamaDapur(), items.size(), sent, received, wasted, items);
    }

    @Transactional(readOnly = true)
    public RealizationReportView realisasi(LocalDate from, LocalDate to, String kitchenId, String schoolId) {
        if (from == null || to == null) throw new ApiException(HttpStatus.BAD_REQUEST, "Parameter dari dan sampai wajib diisi");
        if (from.isAfter(to)) throw new ApiException(HttpStatus.BAD_REQUEST, "Parameter dari tidak boleh setelah sampai");
        Actor actor = ActorContext.require();
        String scopedKitchen = kitchenId;
        if ("KEPALA_SPPG".equals(actor.role()) || "PETUGAS_SPPG".equals(actor.role())) {
            if (kitchenId != null && !kitchenId.equals(actor.dapurId())) throw DataScope.forbidden();
            scopedKitchen = actor.dapurId();
        }
        final String targetKitchen = scopedKitchen;
        Map<String, List<Pengiriman>> bySchool = new LinkedHashMap<>();
        for (Pengiriman shipment : shipments.findAll()) {
            LocalDate date = shipment.getJadwal().getTanggalDistribusi();
            String idDapur = shipment.getDapurId() != null ? shipment.getDapurId() : shipment.getJadwal().getDapur().getId();
            if (date.isBefore(from) || date.isAfter(to) || !FINAL_STATUSES.contains(shipment.getStatus())) continue;
            if (targetKitchen != null && !targetKitchen.equals(idDapur)) continue;
            if (schoolId != null && !schoolId.equals(shipment.getSekolah().getId())) continue;
            bySchool.computeIfAbsent(shipment.getSekolah().getId(), ignored -> new ArrayList<>()).add(shipment);
        }
        List<SchoolRealizationView> items = bySchool.values().stream().map(this::schoolSummary)
                .sorted(Comparator.comparing(SchoolRealizationView::namaSekolah,
                        Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER))).toList();
        int count = items.stream().mapToInt(SchoolRealizationView::jumlahPengiriman).sum();
        int sent = items.stream().mapToInt(SchoolRealizationView::porsiDikirim).sum();
        int received = items.stream().mapToInt(SchoolRealizationView::porsiDiterima).sum();
        int wasted = items.stream().mapToInt(SchoolRealizationView::porsiTerbuang).sum();
        return new RealizationReportView(from, to, targetKitchen, schoolId, count, sent, received, wasted, items);
    }

    private SchoolRealizationView schoolSummary(List<Pengiriman> rows) {
        Pengiriman first = rows.getFirst();
        int sent = rows.stream().mapToInt(row -> value(row.getJumlahPorsiDikirim())).sum();
        int received = rows.stream().mapToInt(this::received).sum();
        int wasted = rows.stream().mapToInt(row -> Math.max(0, value(row.getJumlahPorsiDikirim()) - received(row))).sum();
        return new SchoolRealizationView(first.getSekolah().getId(), first.getSekolah().getNamaSekolah(), rows.size(), sent, received, wasted);
    }

    private DistributionItemView distributionItem(Pengiriman row) {
        int received = row.getStatus() == StatusPengiriman.DITOLAK || row.getStatus() == StatusPengiriman.GAGAL || row.getStatus() == StatusPengiriman.KEDALUWARSA
                ? 0 : received(row);
        return new DistributionItemView(row.getId(), row.getSekolah().getId(), row.getSekolah().getNamaSekolah(), row.getStatus(),
                row.getJumlahPorsiDikirim(), received, Math.max(0, value(row.getJumlahPorsiDikirim()) - received),
                row.getWaktuBerangkat(), row.getWaktuDiterima(), row.getNamaPenerimaSekolah());
    }

    private int received(Pengiriman row) {
        if (row.getStatus() == StatusPengiriman.DITOLAK || row.getStatus() == StatusPengiriman.GAGAL
                || row.getStatus() == StatusPengiriman.KEDALUWARSA) return 0;
        return row.getJumlahPorsiDiterima() == null ? 0 : row.getJumlahPorsiDiterima();
    }

    private int value(Integer value) { return value == null ? 0 : value; }
}
