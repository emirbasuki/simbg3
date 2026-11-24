package id.ac.ui.cs.apap.simbg3.dto;

import java.time.LocalDate;
import java.util.List;

public record RealizationReportView(LocalDate dari, LocalDate sampai, String dapurId,
        String sekolahId, int totalPengiriman, int porsiDikirim, int porsiDiterima,
        int porsiTerbuang, List<SchoolRealizationView> items) { }
