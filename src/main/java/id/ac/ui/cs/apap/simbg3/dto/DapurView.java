package id.ac.ui.cs.apap.simbg3.dto;
import id.ac.ui.cs.apap.simbg3.model.Dapur;
import java.time.OffsetDateTime;
public record DapurView(String id,String namaDapur,String alamat,String wilayah,Integer kapasitasProduksiHarian,String namaPenanggungJawab,String telepon,String status,OffsetDateTime updatedAt) {
 public static DapurView from(Dapur d){return d==null?null:new DapurView(d.getId(),d.getNamaDapur(),d.getAlamat(),d.getWilayah(),d.getKapasitasProduksiHarian(),d.getNamaPenanggungJawab(),d.getTelepon(),d.getStatus(),d.getUpdatedAt());}
}

