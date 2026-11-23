package apap.ti._6.simbg3_2406421440_be.dto;

import java.time.OffsetDateTime;

public record RingkasanKonfirmasiView(
        String id,
        String namaSekolah,
        String namaDapur,
        String namaKurir,
        Integer jumlahPorsiDikirim,
        OffsetDateTime waktuBerangkat,
        OffsetDateTime batasWaktuTiba
) {}
