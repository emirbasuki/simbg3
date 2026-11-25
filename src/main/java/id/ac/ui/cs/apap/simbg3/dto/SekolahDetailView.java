package id.ac.ui.cs.apap.simbg3.dto;

import id.ac.ui.cs.apap.simbg3.model.Sekolah;
import id.ac.ui.cs.apap.simbg3.model.Pengiriman;
import id.ac.ui.cs.apap.simbg3.model.StatusSekolah;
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
        id.ac.ui.cs.apap.simbg3.model.StatusSekolah status,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt,
        List<SekolahRiwayatPengirimanView> riwayatPengiriman,
        Integer penerimaAktifMbg2,
        Integer penerimaAktifTersedia,
        Integer selisihKebutuhan,
        boolean rekapPenerimaTersedia,
        boolean peringatanKebutuhanNegatif,
        boolean sekolahNonaktif
) {
    public static SekolahDetailView from(Sekolah sekolah, List<Pengiriman> pengiriman,
            java.util.Map<String, Object> rekapPenerima, boolean available) {
        Integer aktif = available ? count(rekapPenerima) : null;
        Integer kebutuhan = sekolah.getKebutuhanPorsiHarian();
        Integer tersedia = available && kebutuhan != null && aktif != null ? kebutuhan - aktif : null;
        return new SekolahDetailView(
                sekolah.getId(), DapurView.from(sekolah.getDapur()), sekolah.getNpsn(),
                sekolah.getNamaSekolah(), sekolah.getJenjang(), sekolah.getAlamat(),
                sekolah.getKebutuhanPorsiHarian(), sekolah.getNamaKontak(), sekolah.getTeleponKontak(),
                sekolah.getStatus(), sekolah.getCreatedAt(), sekolah.getUpdatedAt(),
                pengiriman.stream().map(SekolahRiwayatPengirimanView::from).toList(),
                aktif, tersedia, tersedia, available, tersedia != null && tersedia < 0,
                sekolah.getStatus() == StatusSekolah.NONAKTIF
        );
    }

    private static Integer count(java.util.Map<String, Object> summary) {
        if (summary == null) return 0;
        for (String key : java.util.List.of("penerimaAktif", "jumlahPenerimaAktif", "totalPenerimaAktif", "jumlah")) {
            Object value = summary.get(key);
            if (value instanceof Number number) return number.intValue();
        }
        return 0;
    }
}

