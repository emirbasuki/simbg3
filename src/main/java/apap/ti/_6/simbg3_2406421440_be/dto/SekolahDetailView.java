package apap.ti._6.simbg3_2406421440_be.dto;

import apap.ti._6.simbg3_2406421440_be.model.Sekolah;
import apap.ti._6.simbg3_2406421440_be.model.Pengiriman;
import java.time.OffsetDateTime;
import java.util.List;

public record SekolahDetailView(
        String id,
        DapurView dapur,
        String npsn,
        String namaSekolah,
        String jenjang,
        String alamat,
        Integer kebutuhanPorsiHarian,
        String namaKontak,
        String teleponKontak,
        apap.ti._6.simbg3_2406421440_be.model.StatusSekolah status,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt,
        List<SekolahRiwayatPengirimanView> riwayatPengiriman
) {
    public static SekolahDetailView from(Sekolah sekolah, List<Pengiriman> pengiriman) {
        return new SekolahDetailView(
                sekolah.getId(), DapurView.from(sekolah.getDapur()), sekolah.getNpsn(),
                sekolah.getNamaSekolah(), sekolah.getJenjang(), sekolah.getAlamat(),
                sekolah.getKebutuhanPorsiHarian(), sekolah.getNamaKontak(), sekolah.getTeleponKontak(),
                sekolah.getStatus(), sekolah.getCreatedAt(), sekolah.getUpdatedAt(),
                pengiriman.stream().map(SekolahRiwayatPengirimanView::from).toList()
        );
    }
}
