package id.ac.ui.cs.apap.simbg3.dto;
import id.ac.ui.cs.apap.simbg3.model.Kurir;
public record KurirView(String id,String nama,String telepon,String jenisKendaraan,String platNomor){public static KurirView from(Kurir k){return new KurirView(k.getId(),k.getNama(),k.getTelepon(),k.getJenisKendaraan(),k.getPlatNomor());}}

