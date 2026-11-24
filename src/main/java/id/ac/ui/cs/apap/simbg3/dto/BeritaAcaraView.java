package id.ac.ui.cs.apap.simbg3.dto;

import java.time.LocalDate;
import java.util.List;

public record BeritaAcaraView(String jadwalId, LocalDate tanggalDistribusi, String dapurId,
        String namaDapur, int totalPengiriman, int porsiDikirim, int porsiDiterima,
        int porsiTerbuang, List<DistributionItemView> items) { }
