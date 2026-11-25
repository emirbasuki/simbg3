package id.ac.ui.cs.apap.simbg3.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record UpdatePengirimanPayload(
        @NotBlank String id,
        @NotNull @Positive Integer jumlahPorsiDikirim) {}

