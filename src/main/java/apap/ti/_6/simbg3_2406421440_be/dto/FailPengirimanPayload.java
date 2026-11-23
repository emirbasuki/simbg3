package apap.ti._6.simbg3_2406421440_be.dto;

import jakarta.validation.constraints.NotBlank;

public record FailPengirimanPayload(@NotBlank String id, @NotBlank String alasan) {}
