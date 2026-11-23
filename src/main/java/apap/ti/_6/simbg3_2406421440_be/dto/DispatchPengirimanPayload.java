package apap.ti._6.simbg3_2406421440_be.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.OffsetDateTime;

public record DispatchPengirimanPayload(
        @NotBlank String id,
        @NotBlank String kurirId,
        @NotNull OffsetDateTime waktuBerangkat) {}
