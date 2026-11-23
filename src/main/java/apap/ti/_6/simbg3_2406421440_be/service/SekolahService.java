package apap.ti._6.simbg3_2406421440_be.service;

import apap.ti._6.simbg3_2406421440_be.dto.*;
import apap.ti._6.simbg3_2406421440_be.model.*;
import apap.ti._6.simbg3_2406421440_be.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Service
public class SekolahService {
    private final SekolahRepository sekolahRepo; private final DapurRepository dapurRepo; private final PengirimanRepository pengirimanRepo;
    public SekolahService(SekolahRepository sekolahRepo,DapurRepository dapurRepo,PengirimanRepository pengirimanRepo){this.sekolahRepo=sekolahRepo;this.dapurRepo=dapurRepo;this.pengirimanRepo=pengirimanRepo;}
    @Transactional(readOnly=true) public List<SekolahView> findAll(){return sekolahRepo.findAll().stream().map(SekolahView::from).toList();}
    @Transactional(readOnly=true) public SekolahDetailView findById(String id){
        Sekolah sekolah = requireSchool(id);
        return SekolahDetailView.from(sekolah, pengirimanRepo.findBySekolah_IdOrderByJadwal_TanggalDistribusiDesc(id));
    }
    @Transactional public SekolahView create(SekolahPayload p){
        if(sekolahRepo.existsByNpsn(p.npsn())) throw new IllegalArgumentException("NPSN sudah terdaftar");
        Dapur d=requireKitchen(p.dapurId()); validateCapacity(p,d);
        Sekolah s=new Sekolah(); s.setId(nextId()); apply(s,p,d); s.setStatus(StatusSekolah.AKTIF); return SekolahView.from(sekolahRepo.save(s));
    }
    @Transactional public SekolahView update(String id,SekolahPayload p){
        Sekolah s=requireSchool(id); if(s.getStatus()==StatusSekolah.NONAKTIF) throw new IllegalStateException("Sekolah nonaktif tidak dapat diubah");
        if(!s.getNpsn().equals(p.npsn())) throw new IllegalStateException("NPSN sekolah tidak dapat diubah");
        if(sekolahRepo.existsByNpsnAndIdNot(p.npsn(),id)) throw new IllegalArgumentException("NPSN sudah terdaftar");
        Dapur d=requireKitchen(p.dapurId()); validateCapacity(p,d);
        if(!s.getDapur().getId().equals(d.getId()) && hasActiveDelivery(id)) throw new IllegalStateException("Dapur sekolah tidak dapat diubah selama ada pengiriman aktif");
        apply(s,p,d); return SekolahView.from(s);
    }
    @Transactional public SekolahView deactivate(String id){
        Sekolah s=requireSchool(id); if(s.getStatus()==StatusSekolah.NONAKTIF) throw new IllegalStateException("Sekolah sudah berstatus Nonaktif");
        if(hasActiveDelivery(id)) throw new IllegalStateException("Sekolah masih memiliki pengiriman Dijadwalkan atau Dalam Perjalanan");
        s.setStatus(StatusSekolah.NONAKTIF); return SekolahView.from(s);
    }
    private void apply(Sekolah s,SekolahPayload p,Dapur d){s.setDapur(d);s.setNpsn(p.npsn());s.setNamaSekolah(p.namaSekolah());s.setJenjang(p.jenjang());s.setAlamat(p.alamat());s.setKebutuhanPorsiHarian(p.kebutuhanPorsiHarian());s.setNamaKontak(p.namaKontak());s.setTeleponKontak(p.teleponKontak());}
    private void validateCapacity(SekolahPayload p,Dapur d){if(p.kebutuhanPorsiHarian()>d.getKapasitasProduksiHarian()) throw new IllegalArgumentException("Kebutuhan porsi melebihi kapasitas produksi dapur");}
    private boolean hasActiveDelivery(String id){return pengirimanRepo.existsBySekolah_IdAndStatusIn(id,List.of(StatusPengiriman.DIJADWALKAN,StatusPengiriman.DALAM_PERJALANAN));}
    private Sekolah requireSchool(String id){return sekolahRepo.findById(id).orElseThrow(()->new NoSuchElementException("Sekolah tidak ditemukan"));}
    private Dapur requireKitchen(String id){return dapurRepo.findById(id).orElseThrow(()->new NoSuchElementException("Dapur tidak ditemukan"));}
    private String nextId(){String id; do{id="SKL"+String.format("%04d",new Random().nextInt(10000));}while(sekolahRepo.existsById(id));return id;}
}
