package apap.ti._6.simbg3_2406421440_be.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

public record UpdateSekolahPayload(
        @NotBlank String id,
        @NotBlank String dapurId,
        @NotBlank @Pattern(regexp="[0-9]{8}", message="harus 8 digit angka") String npsn,
        @NotBlank String namaSekolah,
        @NotBlank @Pattern(regexp="SD|SMP|SMA/SMK") String jenjang,
        @NotBlank String alamat,
        @NotNull @Positive Integer kebutuhanPorsiHarian,
        @NotBlank String namaKontak,
        @NotBlank String teleponKontak
) {}
