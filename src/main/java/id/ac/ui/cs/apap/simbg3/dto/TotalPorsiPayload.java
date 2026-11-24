package id.ac.ui.cs.apap.simbg3.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record TotalPorsiPayload(@NotNull @Positive Integer totalPorsiTersedia) {}

