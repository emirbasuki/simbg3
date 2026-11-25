package id.ac.ui.cs.apap.simbg3.dapur;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

public record DapurRequest(String id, @NotBlank(message = "Nama dapur wajib diisi") String namaDapur,
                           @NotBlank(message = "Alamat dapur wajib diisi") String alamat,
                           @Positive(message = "Kapasitas produksi harian harus lebih dari 0")
                           Integer kapasitasProduksiHarian) { }
