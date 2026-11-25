package id.ac.ui.cs.apap.simbg3.dto;

import java.time.LocalDate;
import java.util.List;

public record InternalRealizationView(String groupBy, LocalDate dari, LocalDate sampai,
        int totalPengiriman, int porsiDikirim, int porsiDiterima, int porsiTerbuang,
        List<InternalRealizationGroupView> items) { }
