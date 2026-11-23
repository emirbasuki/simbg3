package apap.ti._6.simbg3_2406421440_be.dto;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
public record JadwalPayload(@NotBlank String dapurId,@NotNull @FutureOrPresent LocalDate tanggalDistribusi,@NotNull @Positive Integer totalPorsiTersedia) {}
