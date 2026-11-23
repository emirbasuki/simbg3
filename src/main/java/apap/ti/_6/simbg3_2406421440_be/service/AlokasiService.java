package apap.ti._6.simbg3_2406421440_be.service;

import apap.ti._6.simbg3_2406421440_be.dto.*;
import apap.ti._6.simbg3_2406421440_be.model.*;
import apap.ti._6.simbg3_2406421440_be.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Service
public class AlokasiService {
 private final JadwalDistribusiRepository jadwalRepo;private final SekolahRepository sekolahRepo;private final PengirimanRepository pengirimanRepo;private final RiwayatStatusPengirimanRepository riwayatRepo;
 public AlokasiService(JadwalDistribusiRepository j,SekolahRepository s,PengirimanRepository p,RiwayatStatusPengirimanRepository r){jadwalRepo=j;sekolahRepo=s;pengirimanRepo=p;riwayatRepo=r;}
 @Transactional(readOnly=true) public List<PengirimanView> bySchedule(String id){requireSchedule(id);return pengirimanRepo.findByJadwal_IdOrderByCreatedAtAsc(id).stream().map(PengirimanView::from).toList();}
 @Transactional public PengirimanView create(String jadwalId,AlokasiPayload payload){
  JadwalDistribusi j=requireSchedule(jadwalId);draft(j);
  Sekolah s=sekolahRepo.findById(payload.sekolahId()).orElseThrow(()->new NoSuchElementException("Sekolah tidak ditemukan"));
  if(s.getStatus()!=StatusSekolah.AKTIF)throw new IllegalStateException("Sekolah nonaktif tidak dapat menerima alokasi");
  if(!s.getDapur().getId().equals(j.getDapur().getId()))throw new IllegalStateException("Sekolah tidak dilayani oleh dapur pada jadwal ini");
  if(pengirimanRepo.existsByJadwal_IdAndSekolah_IdAndStatusNot(jadwalId,s.getId(),StatusPengiriman.DIBATALKAN))throw new IllegalStateException("Sekolah sudah memiliki alokasi pada jadwal ini");
  if(payload.jumlahPorsiDikirim()<s.getKebutuhanPorsiHarian())throw new IllegalArgumentException("Jumlah porsi tidak boleh kurang dari kebutuhan harian sekolah");
  if(j.getTotalPorsiDialokasikan()+payload.jumlahPorsiDikirim()>j.getTotalPorsiTersedia())throw new IllegalStateException("Jumlah porsi melebihi sisa porsi jadwal");
  Pengiriman p=new Pengiriman();p.setId(nextId("PGR",pengirimanRepo));p.setJadwal(j);p.setSekolah(s);p.setKebutuhanPorsi(s.getKebutuhanPorsiHarian());p.setJumlahPorsiDikirim(payload.jumlahPorsiDikirim());p.setStatus(StatusPengiriman.DIJADWALKAN);
  pengirimanRepo.save(p);j.setTotalPorsiDialokasikan(j.getTotalPorsiDialokasikan()+p.getJumlahPorsiDikirim());record(p,null,StatusPengiriman.DIJADWALKAN,"Alokasi dibuat");return PengirimanView.from(p);
 }
 @Transactional public PengirimanView changeAmount(String id,int amount){
  Pengiriman p=requireShipment(id);JadwalDistribusi j=p.getJadwal();draft(j);
  if(p.getStatus()!=StatusPengiriman.DIJADWALKAN)throw new IllegalStateException("Hanya alokasi yang masih Dijadwalkan yang dapat diubah");
  if(amount<p.getKebutuhanPorsi())throw new IllegalArgumentException("Jumlah porsi tidak boleh kurang dari snapshot kebutuhan sekolah");
  int total=j.getTotalPorsiDialokasikan()-p.getJumlahPorsiDikirim()+amount;
  if(total>j.getTotalPorsiTersedia())throw new IllegalStateException("Total alokasi setelah perubahan melebihi porsi tersedia");
  j.setTotalPorsiDialokasikan(total);p.setJumlahPorsiDikirim(amount);return PengirimanView.from(p);
 }
 @Transactional public PengirimanView cancel(String id,String reason){
  Pengiriman p=requireShipment(id);draft(p.getJadwal());
  if(p.getStatus()!=StatusPengiriman.DIJADWALKAN)throw new IllegalStateException("Hanya alokasi Dijadwalkan yang dapat dibatalkan");
  String note=reason==null||reason.isBlank()?"Alokasi dibatalkan":reason;
  p.setStatus(StatusPengiriman.DIBATALKAN);p.getJadwal().setTotalPorsiDialokasikan(p.getJadwal().getTotalPorsiDialokasikan()-p.getJumlahPorsiDikirim());record(p,StatusPengiriman.DIJADWALKAN,StatusPengiriman.DIBATALKAN,note);return PengirimanView.from(p);
 }
 @Transactional public PengirimanView removeDraftAllocation(String id){return cancel(id,"Alokasi dilepas dari jadwal Draf");}
 @Transactional public GenerateAlokasiView generate(String id){
  JadwalDistribusi j=requireSchedule(id);draft(j);List<Sekolah> active=sekolahRepo.findByDapur_IdAndStatus(j.getDapur().getId(),StatusSekolah.AKTIF);
  List<Sekolah> unassigned=active.stream().filter(s->!pengirimanRepo.existsByJadwal_IdAndSekolah_IdAndStatusNot(id,s.getId(),StatusPengiriman.DIBATALKAN)).toList();
  int needed=unassigned.stream().mapToInt(Sekolah::getKebutuhanPorsiHarian).sum();int remaining=j.getTotalPorsiTersedia()-j.getTotalPorsiDialokasikan();
  if(needed>remaining)throw new IllegalStateException("Sisa porsi tidak mencukupi. Tidak ada alokasi yang dibuat");
  List<PengirimanView> created=new ArrayList<>();
  for(Sekolah s:unassigned){Pengiriman p=new Pengiriman();p.setId(nextId("PGR",pengirimanRepo));p.setJadwal(j);p.setSekolah(s);p.setKebutuhanPorsi(s.getKebutuhanPorsiHarian());p.setJumlahPorsiDikirim(s.getKebutuhanPorsiHarian());p.setStatus(StatusPengiriman.DIJADWALKAN);pengirimanRepo.save(p);record(p,null,StatusPengiriman.DIJADWALKAN,"Alokasi dibuat otomatis");created.add(PengirimanView.from(p));}
  j.setTotalPorsiDialokasikan(j.getTotalPorsiDialokasikan()+needed);return new GenerateAlokasiView(created,j.getTotalPorsiDialokasikan());
 }
 private void record(Pengiriman p,StatusPengiriman before,StatusPengiriman after,String note){RiwayatStatusPengiriman r=new RiwayatStatusPengiriman();r.setId(nextId("RWT",riwayatRepo));r.setPengiriman(p);r.setStatusSebelumnya(before);r.setStatusBaru(after);r.setKeterangan(note);riwayatRepo.save(r);}
 private void draft(JadwalDistribusi j){if(j.getStatus()!=StatusJadwal.DRAF)throw new IllegalStateException("Jadwal harus berstatus Draf untuk mengelola alokasi");}
 private JadwalDistribusi requireSchedule(String id){return jadwalRepo.findById(id).orElseThrow(()->new NoSuchElementException("Jadwal distribusi tidak ditemukan"));}
 private Pengiriman requireShipment(String id){return pengirimanRepo.findById(id).orElseThrow(()->new NoSuchElementException("Pengiriman tidak ditemukan"));}
 private String nextId(String prefix,org.springframework.data.repository.CrudRepository<?,String> repo){String id;do{id=prefix+String.format("%04d",new Random().nextInt(10000));}while(repo.existsById(id));return id;}
}
