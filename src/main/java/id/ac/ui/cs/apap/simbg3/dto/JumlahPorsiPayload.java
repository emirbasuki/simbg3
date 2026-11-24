package id.ac.ui.cs.apap.simbg3.dto;
import jakarta.validation.constraints.*;
public record JumlahPorsiPayload(@NotNull @Positive Integer jumlahPorsiDikirim) {}

