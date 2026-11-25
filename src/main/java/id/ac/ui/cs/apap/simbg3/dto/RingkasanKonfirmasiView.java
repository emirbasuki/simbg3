package id.ac.ui.cs.apap.simbg3.dto;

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

