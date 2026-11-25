package id.ac.ui.cs.apap.simbg3.dto;

import id.ac.ui.cs.apap.simbg3.model.StatusJadwal;
import java.time.LocalDate;
import java.util.List;

public record ScheduleCopyView(String jadwalId, LocalDate tanggalDistribusi, StatusJadwal status,
        Integer totalPorsiTersedia, Integer totalPorsiDialokasikan,
        List<ScheduleCopyAllocationView> pengiriman, List<SkippedSchoolView> dilewati) { }
