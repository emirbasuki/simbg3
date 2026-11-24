package id.ac.ui.cs.apap.simbg3.dto;
import jakarta.validation.constraints.*;
public record AlokasiPayload(@NotBlank String sekolahId,@NotNull @Positive Integer jumlahPorsiDikirim) {}

