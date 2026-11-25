package id.ac.ui.cs.apap.simbg3.dto;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
public record JadwalPayload(@NotBlank String dapurId,@NotNull @FutureOrPresent LocalDate tanggalDistribusi,@NotNull @Positive Integer totalPorsiTersedia) {}

