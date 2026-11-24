package id.ac.ui.cs.apap.simbg3.dto;
import id.ac.ui.cs.apap.simbg3.model.*;
import java.time.OffsetDateTime;
public record SekolahView(String id,DapurView dapur,String npsn,String namaSekolah,String jenjang,String alamat,Integer kebutuhanPorsiHarian,String namaKontak,String teleponKontak,StatusSekolah status,OffsetDateTime createdAt,OffsetDateTime updatedAt,String operatorSekolahId,OffsetDateTime updatedAtMbg2,OffsetDateTime terakhirSinkronAt) {
 public static SekolahView from(Sekolah s){return new SekolahView(s.getId(),DapurView.from(s.getDapur()),s.getNpsn(),s.getNamaSekolah(),s.getJenjang(),s.getAlamat(),s.getKebutuhanPorsiHarian(),s.getNamaKontak(),s.getTeleponKontak(),s.getStatus(),s.getCreatedAt(),s.getUpdatedAt(),s.getOperatorSekolahId(),s.getUpdatedAtMbg2(),s.getTerakhirSinkronAt());}
}

