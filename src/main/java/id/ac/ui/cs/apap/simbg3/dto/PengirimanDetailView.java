package id.ac.ui.cs.apap.simbg3.dto;

import id.ac.ui.cs.apap.simbg3.model.*;
import id.ac.ui.cs.apap.simbg3.security.Actor;
import id.ac.ui.cs.apap.simbg3.security.ActorContext;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.OffsetDateTime;
import java.util.List;

public record PengirimanDetailView(String id, String jadwalId, SekolahView sekolah, DapurView dapur,
        KurirView kurir, Integer kebutuhanPorsi, Integer jumlahPorsiDikirim, StatusPengiriman status,
        @JsonInclude(JsonInclude.Include.NON_NULL) String kodeKonfirmasi,
        OffsetDateTime waktuBerangkat, OffsetDateTime batasWaktuTiba,
        OffsetDateTime waktuDiterima, Integer jumlahPorsiDiterima, KondisiPenerimaan kondisiPenerimaan,
        String namaPenerimaSekolah, String catatanPenerimaan, OffsetDateTime createdAt,
        OffsetDateTime updatedAt, String menuSiklusId, List<RiwayatView> riwayat) {
    public static PengirimanDetailView from(Pengiriman p, List<RiwayatStatusPengiriman> history) {
        Actor actor = ActorContext.current();
        String code = actor != null && java.util.List.of("ADMIN", "KEPALA_SPPG", "PETUGAS_SPPG")
                .contains(actor.role()) ? p.getKodeKonfirmasi() : null;
        Dapur kitchen = p.getJadwal().getDapur();
        return new PengirimanDetailView(p.getId(), p.getJadwal().getId(), SekolahView.from(p.getSekolah()),
                DapurView.from(kitchen), p.getKurir() == null ? null : KurirView.from(p.getKurir()),
                p.getKebutuhanPorsi(), p.getJumlahPorsiDikirim(), p.getStatus(), code, p.getWaktuBerangkat(),
                p.getBatasWaktuTiba(), p.getWaktuDiterima(), p.getJumlahPorsiDiterima(),
                p.getKondisiPenerimaan(), p.getNamaPenerimaSekolah(), p.getCatatanPenerimaan(),
                p.getCreatedAt(), p.getUpdatedAt(), p.getMenuSiklusId(),
                history.stream().map(RiwayatView::from).toList());
    }
}
