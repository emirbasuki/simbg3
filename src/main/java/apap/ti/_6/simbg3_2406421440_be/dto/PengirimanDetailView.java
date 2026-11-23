package apap.ti._6.simbg3_2406421440_be.dto;
import apap.ti._6.simbg3_2406421440_be.model.*;
import java.time.OffsetDateTime;
import java.util.List;
public record PengirimanDetailView(String id,String jadwalId,SekolahView sekolah,DapurView dapur,KurirView kurir,Integer kebutuhanPorsi,Integer jumlahPorsiDikirim,StatusPengiriman status,String kodeKonfirmasi,OffsetDateTime waktuBerangkat,OffsetDateTime batasWaktuTiba,OffsetDateTime waktuDiterima,Integer jumlahPorsiDiterima,KondisiPenerimaan kondisiPenerimaan,String namaPenerimaSekolah,String catatanPenerimaan,OffsetDateTime createdAt,OffsetDateTime updatedAt,List<RiwayatView> riwayat) {
 public static PengirimanDetailView from(Pengiriman p,List<RiwayatStatusPengiriman> history){return new PengirimanDetailView(p.getId(),p.getJadwal().getId(),SekolahView.from(p.getSekolah()),DapurView.from(p.getJadwal().getDapur()),p.getKurir()==null?null:KurirView.from(p.getKurir()),p.getKebutuhanPorsi(),p.getJumlahPorsiDikirim(),p.getStatus(),p.getKodeKonfirmasi(),p.getWaktuBerangkat(),p.getBatasWaktuTiba(),p.getWaktuDiterima(),p.getJumlahPorsiDiterima(),p.getKondisiPenerimaan(),p.getNamaPenerimaSekolah(),p.getCatatanPenerimaan(),p.getCreatedAt(),p.getUpdatedAt(),history.stream().map(RiwayatView::from).toList());}
}
