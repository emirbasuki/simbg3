package id.ac.ui.cs.apap.simbg3.dto;

import id.ac.ui.cs.apap.simbg3.model.Pengiriman;
import id.ac.ui.cs.apap.simbg3.model.StatusPengiriman;
import java.time.LocalDate;

public record SekolahRiwayatPengirimanView(
        String pengirimanId,
        LocalDate tanggalDistribusi,
        Integer jumlahPorsiDikirim,
        Integer jumlahPorsiDiterima,
        StatusPengiriman status
) {
    public static SekolahRiwayatPengirimanView from(Pengiriman pengiriman) {
        return new SekolahRiwayatPengirimanView(
                pengiriman.getId(),
                pengiriman.getJadwal().getTanggalDistribusi(),
                pengiriman.getJumlahPorsiDikirim(),
                pengiriman.getJumlahPorsiDiterima(),
                pengiriman.getStatus()
        );
    }
}

