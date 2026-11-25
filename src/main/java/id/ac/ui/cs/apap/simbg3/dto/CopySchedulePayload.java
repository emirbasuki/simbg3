package id.ac.ui.cs.apap.simbg3.dto;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record CopySchedulePayload(@NotNull LocalDate tanggalDistribusi) { }
