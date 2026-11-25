package id.ac.ui.cs.apap.simbg3.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.OffsetDateTime;

public record DispatchPengirimanPayload(
        @NotBlank String id,
        @NotBlank String kurirId,
        @NotNull OffsetDateTime waktuBerangkat) {}

