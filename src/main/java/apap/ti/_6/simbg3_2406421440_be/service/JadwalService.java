package apap.ti._6.simbg3_2406421440_be.service;

import apap.ti._6.simbg3_2406421440_be.dto.*;
import apap.ti._6.simbg3_2406421440_be.model.*;
import apap.ti._6.simbg3_2406421440_be.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.*;
import java.util.*;

@Service
public class JadwalService {
    private final JadwalDistribusiRepository jadwalRepo; private final DapurRepository dapurRepo; private final SekolahRepository sekolahRepo;
    private final PengirimanRepository pengirimanRepo; private final RiwayatStatusPengirimanRepository riwayatRepo;
    public JadwalService(JadwalDistribusiRepository j,DapurRepository d,SekolahRepository s,PengirimanRepository p,RiwayatStatusPengirimanRepository r){jadwalRepo=j;dapurRepo=d;sekolahRepo=s;pengirimanRepo=p;riwayatRepo=r;}
    @Transactional(readOnly=true) public List<JadwalView> all(){return jadwalRepo.findAllByOrderByTanggalDistribusiDesc().stream().map(JadwalView::from).toList();}
    @Transactional(readOnly=true) public JadwalView get(String id){return JadwalView.from(require(id));}
    @Transactional public JadwalView create(JadwalPayload p){
        Dapur d=dapurRepo.findById(p.dapurId()).orElseThrow(()->new NoSuchElementException("Dapur tidak ditemukan"));
        if(p.tanggalDistribusi().isBefore(LocalDate.now(ZoneId.of("Asia/Jakarta")))) throw new IllegalArgumentException("Tanggal distribusi tidak boleh di masa lalu");
        if(p.totalPorsiTersedia()>d.getKapasitasProduksiHarian()) throw new IllegalArgumentException("Porsi tersedia melebihi kapasitas produksi dapur");
        if(jadwalRepo.existsByDapur_IdAndTanggalDistribusiAndStatusNot(d.getId(),p.tanggalDistribusi(),StatusJadwal.DIBATALKAN)) throw new IllegalStateException("Dapur sudah memiliki jadwal aktif pada tanggal tersebut");
        JadwalDistribusi j=new JadwalDistribusi();j.setId(nextId("JDL",jadwalRepo));j.setDapur(d);j.setTanggalDistribusi(p.tanggalDistribusi());j.setTotalPorsiTersedia(p.totalPorsiTersedia());j.setTotalPorsiDialokasikan(0);j.setStatus(StatusJadwal.DRAF);
        return JadwalView.from(jadwalRepo.save(j));
    }
    @Transactional public JadwalView update(String id,Integer total){
        JadwalDistribusi j=require(id); assertDraft(j);
        if(total==null||total<=0) throw new IllegalArgumentException("totalPorsiTersedia harus lebih dari 0");
        if(total>j.getDapur().getKapasitasProduksiHarian()) throw new IllegalArgumentException("Porsi tersedia melebihi kapasitas produksi dapur");
        if(total<j.getTotalPorsiDialokasikan()) throw new IllegalArgumentException("Porsi tersedia tidak boleh kurang dari jumlah yang sudah dialokasikan");
        j.setTotalPorsiTersedia(total);return JadwalView.from(j);
    }
    @Transactional public JadwalView finalizeSchedule(String id){
        JadwalDistribusi j=require(id);assertDraft(j);
        List<Sekolah> active=sekolahRepo.findByDapur_IdAndStatus(j.getDapur().getId(),StatusSekolah.AKTIF);
        if(active.isEmpty()) throw new IllegalStateException("Jadwal memerlukan setidaknya satu sekolah aktif");
        List<Pengiriman> allocated=pengirimanRepo.findByJadwal_IdAndStatusNot(id,StatusPengiriman.DIBATALKAN);
        Set<String> schoolIds=new HashSet<>(); allocated.forEach(p->schoolIds.add(p.getSekolah().getId()));
        List<String> missing=active.stream().filter(s->!schoolIds.contains(s.getId())).map(Sekolah::getNamaSekolah).toList();
        if(!missing.isEmpty()) throw new IllegalStateException("Belum teralokasi: "+String.join(", ",missing));
        if(allocated.isEmpty()) throw new IllegalStateException("Jadwal harus memiliki minimal satu pengiriman");
        j.setStatus(StatusJadwal.FINAL);return JadwalView.from(j);
    }
    @Transactional public JadwalView cancel(String id,String reason){
        JadwalDistribusi j=require(id);
        if(j.getStatus()!=StatusJadwal.DRAF&&j.getStatus()!=StatusJadwal.FINAL)throw new IllegalStateException("Jadwal ini tidak dapat dibatalkan");
        if(reason==null||reason.isBlank())throw new IllegalArgumentException("Alasan pembatalan wajib diisi");
        if(pengirimanRepo.existsByJadwal_IdAndStatusIn(id,List.of(StatusPengiriman.DALAM_PERJALANAN,StatusPengiriman.DITERIMA,StatusPengiriman.DITERIMA_SEBAGIAN,StatusPengiriman.DITOLAK,StatusPengiriman.KEDALUWARSA,StatusPengiriman.GAGAL)))
            throw new IllegalStateException("Jadwal tidak dapat dibatalkan karena sudah ada pengiriman yang diberangkatkan");
        for(Pengiriman p:pengirimanRepo.findByJadwal_IdAndStatusNot(id,StatusPengiriman.DIBATALKAN)){
            StatusPengiriman previous=p.getStatus();p.setStatus(StatusPengiriman.DIBATALKAN);record(p,previous,StatusPengiriman.DIBATALKAN,reason);
        }
        j.setTotalPorsiDialokasikan(0);j.setStatus(StatusJadwal.DIBATALKAN);j.setAlasanPembatalan(reason);return JadwalView.from(j);
    }
    private void record(Pengiriman p,StatusPengiriman previous,StatusPengiriman next,String note){RiwayatStatusPengiriman r=new RiwayatStatusPengiriman();r.setId(nextId("RWT",riwayatRepo));r.setPengiriman(p);r.setStatusSebelumnya(previous);r.setStatusBaru(next);r.setKeterangan(note);riwayatRepo.save(r);}
    private void assertDraft(JadwalDistribusi j){if(j.getStatus()!=StatusJadwal.DRAF)throw new IllegalStateException("Hanya jadwal berstatus Draf yang dapat diubah");}
    private JadwalDistribusi require(String id){return jadwalRepo.findById(id).orElseThrow(()->new NoSuchElementException("Jadwal distribusi tidak ditemukan"));}
    private String nextId(String prefix,org.springframework.data.repository.CrudRepository<?,String> repository){String id;do{id=prefix+String.format("%04d",new Random().nextInt(10000));}while(repository.existsById(id));return id;}
}
