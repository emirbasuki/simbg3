package apap.ti._6.simbg3_2406421440_be.dto;
import apap.ti._6.simbg3_2406421440_be.model.*;
import java.time.OffsetDateTime;
public record SekolahView(String id,DapurView dapur,String npsn,String namaSekolah,String jenjang,String alamat,Integer kebutuhanPorsiHarian,String namaKontak,String teleponKontak,StatusSekolah status,OffsetDateTime createdAt,OffsetDateTime updatedAt) {
 public static SekolahView from(Sekolah s){return new SekolahView(s.getId(),DapurView.from(s.getDapur()),s.getNpsn(),s.getNamaSekolah(),s.getJenjang(),s.getAlamat(),s.getKebutuhanPorsiHarian(),s.getNamaKontak(),s.getTeleponKontak(),s.getStatus(),s.getCreatedAt(),s.getUpdatedAt());}
}
