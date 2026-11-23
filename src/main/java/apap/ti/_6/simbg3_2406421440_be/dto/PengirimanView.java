package apap.ti._6.simbg3_2406421440_be.dto;
import apap.ti._6.simbg3_2406421440_be.model.*;
import java.time.OffsetDateTime;
public record PengirimanView(String id,String jadwalId,SekolahView sekolah,String kurirId,String namaKurir,Integer kebutuhanPorsi,Integer jumlahPorsiDikirim,StatusPengiriman status,String kodeKonfirmasi,OffsetDateTime waktuBerangkat,OffsetDateTime batasWaktuTiba,OffsetDateTime waktuDiterima,Integer jumlahPorsiDiterima,KondisiPenerimaan kondisiPenerimaan,String namaPenerimaSekolah,String catatanPenerimaan,OffsetDateTime createdAt,OffsetDateTime updatedAt) {
 public static PengirimanView from(Pengiriman p){return new PengirimanView(p.getId(),p.getJadwal().getId(),SekolahView.from(p.getSekolah()),p.getKurir()==null?null:p.getKurir().getId(),p.getKurir()==null?null:p.getKurir().getNama(),p.getKebutuhanPorsi(),p.getJumlahPorsiDikirim(),p.getStatus(),p.getKodeKonfirmasi(),p.getWaktuBerangkat(),p.getBatasWaktuTiba(),p.getWaktuDiterima(),p.getJumlahPorsiDiterima(),p.getKondisiPenerimaan(),p.getNamaPenerimaSekolah(),p.getCatatanPenerimaan(),p.getCreatedAt(),p.getUpdatedAt());}
}
