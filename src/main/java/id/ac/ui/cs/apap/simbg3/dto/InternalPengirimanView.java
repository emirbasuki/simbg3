package id.ac.ui.cs.apap.simbg3.dto;

import id.ac.ui.cs.apap.simbg3.model.Pengiriman;
import id.ac.ui.cs.apap.simbg3.model.StatusPengiriman;
import java.time.LocalDate;
import java.time.OffsetDateTime;

public record InternalPengirimanView(String id, String jadwalId, String sekolahId,
        String dapurId, String namaDapur, LocalDate tanggalDistribusi, StatusPengiriman status,
        boolean sudahSampai, Integer jumlahPorsiDikirim, Integer jumlahPorsiDiterima,
        OffsetDateTime waktuDiterima, String menuSiklusId, Integer porsiTerbuang) {
    public static InternalPengirimanView from(Pengiriman p) {
        StatusPengiriman status = p.getStatus();
        boolean arrived = status == StatusPengiriman.DITERIMA || status == StatusPengiriman.DITERIMA_SEBAGIAN
                || status == StatusPengiriman.DITOLAK || status == StatusPengiriman.KEDALUWARSA;
        String kitchenId = p.getDapurId() != null ? p.getDapurId() : p.getJadwal().getDapur().getId();
        String kitchenName = p.getNamaDapur() != null ? p.getNamaDapur() : p.getJadwal().getDapur().getNamaDapur();
        int sent=p.getJumlahPorsiDikirim()==null?0:p.getJumlahPorsiDikirim();
        int received=p.getJumlahPorsiDiterima()==null?0:p.getJumlahPorsiDiterima();
        if(status==StatusPengiriman.GAGAL||status==StatusPengiriman.KEDALUWARSA||status==StatusPengiriman.DITOLAK)received=0;
        return new InternalPengirimanView(p.getId(), p.getJadwal().getId(), p.getSekolah().getId(),
                kitchenId, kitchenName, p.getJadwal().getTanggalDistribusi(), status, arrived,
                p.getJumlahPorsiDikirim(), p.getJumlahPorsiDiterima(), p.getWaktuDiterima(), p.getMenuSiklusId(),
                Math.max(0, sent-received));
    }
}
