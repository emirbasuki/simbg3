package id.ac.ui.cs.apap.simbg3.config;

import id.ac.ui.cs.apap.simbg3.model.*;
import id.ac.ui.cs.apap.simbg3.repository.*;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import java.util.List;

@Configuration
public class ReferenceDataSeeder {
    @Bean
    @Order(1)
    ApplicationRunner seedReferenceData(DapurRepository dapurRepo, KurirRepository kurirRepo) {
        return args -> {
            String[] names={"SPPG Melati","SPPG Kenanga","SPPG Cempaka","SPPG Anggrek","SPPG Mawar"};
            String[] regions={"Jakarta Pusat","Jakarta Selatan","Depok","Bogor","Bekasi"};
            int[] capacities={1000,1200,800,1500,1000};
            for(int i=0;i<names.length;i++) {
                String id="DPR"+String.format("%04d",i+1);
                if(dapurRepo.existsById(id)) continue;
                Dapur d=new Dapur(); d.setId(id); d.setNamaDapur(names[i]);
                d.setAlamat("Jl. Pelayanan Gizi No. "+(i+1)); d.setWilayah(regions[i]); d.setKapasitasProduksiHarian(capacities[i]);
                d.setNamaPenanggungJawab("Penanggung Jawab "+(i+1)); d.setTelepon("021555000"+(i+1)); dapurRepo.save(d);
            }
            String[] couriers={"Andi","Budi","Citra","Dewi","Eko"};
            for(int i=0;i<couriers.length;i++) {
                String id="KR"+String.format("%04d",i+1);
                if(kurirRepo.existsById(id)) continue;
                Kurir k=new Kurir(); k.setId(id); k.setNama(couriers[i]);
                k.setTelepon("08120000000"+(i+1)); k.setJenisKendaraan(i%2==0?"PICKUP":"GRANDMAX");
                k.setPlatNomor("B "+(1000+i)+" SIM"); kurirRepo.save(k);
            }
        };
    }
}

