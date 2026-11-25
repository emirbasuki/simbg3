package id.ac.ui.cs.apap.simbg3.dto;

import id.ac.ui.cs.apap.simbg3.model.*;
import id.ac.ui.cs.apap.simbg3.security.Actor;
import id.ac.ui.cs.apap.simbg3.security.ActorContext;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.LocalDate;
import java.time.OffsetDateTime;

public record PengirimanView(String id, String jadwalId, LocalDate tanggalDistribusi, SekolahView sekolah, String kurirId,
        String namaKurir, Integer kebutuhanPorsi, Integer jumlahPorsiDikirim, StatusPengiriman status,
        @JsonInclude(JsonInclude.Include.NON_NULL) String kodeKonfirmasi,
        OffsetDateTime waktuBerangkat, OffsetDateTime batasWaktuTiba,
        OffsetDateTime waktuDiterima, Integer jumlahPorsiDiterima, KondisiPenerimaan kondisiPenerimaan,
        String namaPenerimaSekolah, String catatanPenerimaan, OffsetDateTime createdAt,
        OffsetDateTime updatedAt, String menuSiklusId, String dapurId, String namaDapur) {
    public static PengirimanView from(Pengiriman p) {
        Actor actor = ActorContext.current();
        String code = actor != null && java.util.List.of("ADMIN", "KEPALA_SPPG", "PETUGAS_SPPG")
                .contains(actor.role()) ? p.getKodeKonfirmasi() : null;
        String kitchenId = p.getDapurId() != null ? p.getDapurId() : p.getJadwal().getDapur().getId();
        String kitchenName = p.getNamaDapur() != null ? p.getNamaDapur() : p.getJadwal().getDapur().getNamaDapur();
        return new PengirimanView(p.getId(), p.getJadwal().getId(), p.getJadwal().getTanggalDistribusi(), SekolahView.from(p.getSekolah()),
                p.getKurir() == null ? null : p.getKurir().getId(),
                p.getKurir() == null ? null : p.getKurir().getNama(), p.getKebutuhanPorsi(),
                p.getJumlahPorsiDikirim(), p.getStatus(), code, p.getWaktuBerangkat(), p.getBatasWaktuTiba(),
                p.getWaktuDiterima(), p.getJumlahPorsiDiterima(), p.getKondisiPenerimaan(),
                p.getNamaPenerimaSekolah(), p.getCatatanPenerimaan(), p.getCreatedAt(), p.getUpdatedAt(),
                p.getMenuSiklusId(), kitchenId, kitchenName);
    }
}
