package apap.ti._6.simbg3_2406421440_be.dto;

import apap.ti._6.simbg3_2406421440_be.model.Pengiriman;
import apap.ti._6.simbg3_2406421440_be.model.StatusPengiriman;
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
