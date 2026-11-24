package id.ac.ui.cs.apap.simbg3.dto;

import id.ac.ui.cs.apap.simbg3.model.KondisiPenerimaan;
import id.ac.ui.cs.apap.simbg3.model.Pengiriman;
import id.ac.ui.cs.apap.simbg3.model.RiwayatStatusPengiriman;
import id.ac.ui.cs.apap.simbg3.model.StatusPengiriman;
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

