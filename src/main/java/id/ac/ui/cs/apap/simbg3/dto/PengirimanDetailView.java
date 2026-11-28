package id.ac.ui.cs.apap.simbg3.dto;

import id.ac.ui.cs.apap.simbg3.model.*;
import id.ac.ui.cs.apap.simbg3.security.Actor;
import id.ac.ui.cs.apap.simbg3.security.ActorContext;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.Duration;
import java.util.List;

public record PengirimanDetailView(String id, String jadwalId, SekolahView sekolah, DapurView dapur,
        KurirView kurir, Integer kebutuhanPorsi, Integer jumlahPorsiDikirim, StatusPengiriman status,
        @JsonInclude(JsonInclude.Include.NON_NULL) String kodeKonfirmasi,
        OffsetDateTime waktuBerangkat, OffsetDateTime batasWaktuTiba,
        OffsetDateTime waktuDiterima, Integer jumlahPorsiDiterima, KondisiPenerimaan kondisiPenerimaan,
        String namaPenerimaSekolah, String catatanPenerimaan, OffsetDateTime createdAt,
        OffsetDateTime updatedAt, String menuSiklusId, List<RiwayatView> riwayat,
        Integer porsiTerbuang, Long lamaPerjalananMenit,
        boolean sekolahNonaktif, LocalDate tanggalDistribusi, StatusJadwal jadwalStatus) {
    public static PengirimanDetailView from(Pengiriman p, List<RiwayatStatusPengiriman> history) {
        Actor actor = ActorContext.current();
        String code = actor != null && java.util.List.of("ADMIN", "KEPALA_SPPG", "PETUGAS_SPPG")
                .contains(actor.role()) ? p.getKodeKonfirmasi() : null;
        Dapur kitchen = p.getJadwal().getDapur();
        boolean terminal = java.util.List.of(StatusPengiriman.DITERIMA, StatusPengiriman.DITERIMA_SEBAGIAN,
                StatusPengiriman.DITOLAK, StatusPengiriman.KEDALUWARSA, StatusPengiriman.GAGAL).contains(p.getStatus());
        int received = java.util.List.of(StatusPengiriman.DITOLAK, StatusPengiriman.KEDALUWARSA,
                StatusPengiriman.GAGAL).contains(p.getStatus()) ? 0
                : (p.getJumlahPorsiDiterima() == null ? 0 : p.getJumlahPorsiDiterima());
        Integer wasted = terminal ? Math.max(0, (p.getJumlahPorsiDikirim() == null ? 0 : p.getJumlahPorsiDikirim()) - received) : null;
        Long journeyMinutes = terminal && p.getWaktuBerangkat() != null && p.getWaktuDiterima() != null
                ? Duration.between(p.getWaktuBerangkat(), p.getWaktuDiterima()).toMinutes() : null;
        return new PengirimanDetailView(p.getId(), p.getJadwal().getId(), SekolahView.from(p.getSekolah()),
                DapurView.from(kitchen), p.getKurir() == null ? null : KurirView.from(p.getKurir()),
                p.getKebutuhanPorsi(), p.getJumlahPorsiDikirim(), p.getStatus(), code, p.getWaktuBerangkat(),
                p.getBatasWaktuTiba(), p.getWaktuDiterima(), p.getJumlahPorsiDiterima(),
                p.getKondisiPenerimaan(), p.getNamaPenerimaSekolah(), p.getCatatanPenerimaan(),
                p.getCreatedAt(), p.getUpdatedAt(), p.getMenuSiklusId(),
                history.stream().map(RiwayatView::from).toList(),
                wasted, journeyMinutes,
                p.getSekolah().getStatus() == StatusSekolah.NONAKTIF,
                p.getJadwal().getTanggalDistribusi(), p.getJadwal().getStatus());
    }
}
