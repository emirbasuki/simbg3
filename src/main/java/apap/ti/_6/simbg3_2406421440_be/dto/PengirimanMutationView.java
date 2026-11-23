package apap.ti._6.simbg3_2406421440_be.dto;

import apap.ti._6.simbg3_2406421440_be.model.KondisiPenerimaan;
import apap.ti._6.simbg3_2406421440_be.model.Pengiriman;
import apap.ti._6.simbg3_2406421440_be.model.RiwayatStatusPengiriman;
import apap.ti._6.simbg3_2406421440_be.model.StatusPengiriman;
import java.time.OffsetDateTime;
import java.util.List;

public record PengirimanMutationView(
        String id, String jadwalId, String sekolahId, String kurirId,
        Integer kebutuhanPorsi, Integer jumlahPorsiDikirim, StatusPengiriman status,
        String kodeKonfirmasi, OffsetDateTime waktuBerangkat, OffsetDateTime batasWaktuTiba,
        OffsetDateTime waktuDiterima, Integer jumlahPorsiDiterima,
        KondisiPenerimaan kondisiPenerimaan, String namaPenerimaSekolah,
        String catatanPenerimaan, OffsetDateTime createdAt, OffsetDateTime updatedAt,
        List<RiwayatView> riwayat) {
    public static PengirimanMutationView from(Pengiriman p, List<RiwayatStatusPengiriman> history) {
        return new PengirimanMutationView(p.getId(), p.getJadwal().getId(), p.getSekolah().getId(),
                p.getKurir() == null ? null : p.getKurir().getId(), p.getKebutuhanPorsi(),
                p.getJumlahPorsiDikirim(), p.getStatus(), p.getKodeKonfirmasi(), p.getWaktuBerangkat(),
                p.getBatasWaktuTiba(), p.getWaktuDiterima(), p.getJumlahPorsiDiterima(),
                p.getKondisiPenerimaan(), p.getNamaPenerimaSekolah(), p.getCatatanPenerimaan(),
                p.getCreatedAt(), p.getUpdatedAt(), history.stream().map(RiwayatView::from).toList());
    }
}
