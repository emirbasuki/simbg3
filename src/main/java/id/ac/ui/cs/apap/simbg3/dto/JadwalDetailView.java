package id.ac.ui.cs.apap.simbg3.dto;

import java.time.LocalDate;
import java.util.List;

public record JadwalDetailView(String id, LocalDate tanggalDistribusi, DapurView dapur,
        int totalPorsiTersedia, int totalPorsiDialokasikan, int sisaPorsi, int jumlahSekolahTeralokasi,
        String status, String alasanPembatalan, List<PengirimanView> pengiriman, List<SekolahView> sekolahBelumDialokasikan) { }
