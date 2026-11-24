package id.ac.ui.cs.apap.simbg3.dto;

import java.time.LocalDate;
import id.ac.ui.cs.apap.simbg3.model.JadwalDistribusi;

public record JadwalListItemView(String id, LocalDate tanggalDistribusi, String dapurId, String namaDapur,
        int totalPorsiTersedia, int totalPorsiDialokasikan, int sisaPorsi, int jumlahSekolahTeralokasi, String status) {
    public static JadwalListItemView from(JadwalDistribusi jadwal, int jumlahSekolah) {
        int available=jadwal.getTotalPorsiTersedia()==null?0:jadwal.getTotalPorsiTersedia();
        int allocated=jadwal.getTotalPorsiDialokasikan()==null?0:jadwal.getTotalPorsiDialokasikan();
        return new JadwalListItemView(jadwal.getId(),jadwal.getTanggalDistribusi(),jadwal.getDapur().getId(),
                jadwal.getDapur().getNamaDapur(),available,allocated,Math.max(0,available-allocated),jumlahSekolah,jadwal.getStatus().name());
    }
}
