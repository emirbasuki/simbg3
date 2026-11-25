package id.ac.ui.cs.apap.simbg3.dto;

import id.ac.ui.cs.apap.simbg3.model.StatusPengiriman;
import java.time.OffsetDateTime;

public record DistributionItemView(String pengirimanId, String sekolahId, String namaSekolah,
        StatusPengiriman status, Integer jumlahPorsiDikirim, Integer jumlahPorsiDiterima,
        Integer porsiTerbuang, OffsetDateTime waktuBerangkat, OffsetDateTime waktuDiterima,
        String namaPenerimaSekolah) { }
