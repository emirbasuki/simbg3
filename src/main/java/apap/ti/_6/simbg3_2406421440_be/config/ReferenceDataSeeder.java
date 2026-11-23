package apap.ti._6.simbg3_2406421440_be.config;

import apap.ti._6.simbg3_2406421440_be.model.*;
import apap.ti._6.simbg3_2406421440_be.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import java.util.List;

@Configuration
public class ReferenceDataSeeder {
    @Bean CommandLineRunner seedReferenceData(DapurRepository dapurRepo, KurirRepository kurirRepo) {
        return args -> {
            if (dapurRepo.count()==0) {
                String[] names={"SPPG Melati","SPPG Kenanga","SPPG Cempaka","SPPG Anggrek","SPPG Mawar"};
                String[] regions={"Jakarta Pusat","Jakarta Selatan","Depok","Bogor","Bekasi"};
                for(int i=0;i<names.length;i++) {
                    Dapur d=new Dapur(); d.setId("DPR"+String.format("%04d",i+1)); d.setNamaDapur(names[i]);
                    d.setAlamat("Jl. Pelayanan Gizi No. "+(i+1)); d.setWilayah(regions[i]); d.setKapasitasProduksiHarian(1000);
                    d.setNamaPenanggungJawab("Penanggung Jawab "+(i+1)); d.setTelepon("021555000"+(i+1)); dapurRepo.save(d);
                }
            }
            if(kurirRepo.count()==0) {
                String[] names={"Andi","Budi","Citra","Dewi","Eko"};
                for(int i=0;i<names.length;i++) {
                    Kurir k=new Kurir(); k.setId("KR"+String.format("%04d",i+1)); k.setNama(names[i]);
                    k.setTelepon("08120000000"+(i+1)); k.setJenisKendaraan(i%2==0?"Pickup":"Grandmax");
                    k.setPlatNomor("B "+(1000+i)+" SIM"); kurirRepo.save(k);
                }
            }
        };
    }
}
