package apap.ti._6.simbg3_2406421440_be.dto;
import jakarta.validation.constraints.*;
public record JumlahPorsiPayload(@NotNull @Positive Integer jumlahPorsiDikirim) {}
