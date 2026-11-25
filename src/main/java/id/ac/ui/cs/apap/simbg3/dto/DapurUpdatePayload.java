package id.ac.ui.cs.apap.simbg3.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record DapurUpdatePayload(@NotBlank String id, @NotBlank String namaDapur, @NotBlank String alamat,
        @NotBlank String wilayah, @NotNull @Min(101) Integer kapasitasProduksiHarian,
        @NotBlank String namaPenanggungJawab, @NotBlank String telepon) {
    public DapurPayload toPayload() {
        return new DapurPayload(namaDapur, alamat, wilayah, kapasitasProduksiHarian, namaPenanggungJawab, telepon);
    }
}
