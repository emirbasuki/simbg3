package apap.ti._6.simbg3_2406421440_be.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CreatePengirimanPayload(
        @NotBlank String jadwalId,
        @NotBlank String sekolahId,
        @NotNull @Positive Integer jumlahPorsiDikirim) {}
