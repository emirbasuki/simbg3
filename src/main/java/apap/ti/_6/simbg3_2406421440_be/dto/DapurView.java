package apap.ti._6.simbg3_2406421440_be.dto;
import apap.ti._6.simbg3_2406421440_be.model.Dapur;
public record DapurView(String id,String namaDapur,String alamat,String wilayah,Integer kapasitasProduksiHarian,String namaPenanggungJawab,String telepon) {
 public static DapurView from(Dapur d){return new DapurView(d.getId(),d.getNamaDapur(),d.getAlamat(),d.getWilayah(),d.getKapasitasProduksiHarian(),d.getNamaPenanggungJawab(),d.getTelepon());}
}
