package apap.ti._6.simbg3_2406421440_be.dto;
import apap.ti._6.simbg3_2406421440_be.model.Kurir;
public record KurirView(String id,String nama,String telepon,String jenisKendaraan,String platNomor){public static KurirView from(Kurir k){return new KurirView(k.getId(),k.getNama(),k.getTelepon(),k.getJenisKendaraan(),k.getPlatNomor());}}
