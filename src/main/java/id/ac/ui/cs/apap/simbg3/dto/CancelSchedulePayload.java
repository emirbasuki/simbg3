package id.ac.ui.cs.apap.simbg3.dto;

import jakarta.validation.constraints.NotBlank;

public record CancelSchedulePayload(@NotBlank String id, @NotBlank String alasanPembatalan) { }
