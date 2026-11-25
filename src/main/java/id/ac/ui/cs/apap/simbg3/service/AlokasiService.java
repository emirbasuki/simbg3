package id.ac.ui.cs.apap.simbg3.service;

import id.ac.ui.cs.apap.simbg3.dto.*;
import id.ac.ui.cs.apap.simbg3.model.*;
import id.ac.ui.cs.apap.simbg3.repository.*;
import id.ac.ui.cs.apap.simbg3.client.Mbg1Client;
import id.ac.ui.cs.apap.simbg3.security.ActorContext;
import id.ac.ui.cs.apap.simbg3.security.DataScope;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Service
public class AlokasiService {
 private final JadwalDistribusiRepository jadwalRepo;private final SekolahRepository sekolahRepo;private final PengirimanRepository pengirimanRepo;private final RiwayatStatusPengirimanRepository riwayatRepo;private final Mbg1Client mbg1Client;
 public AlokasiService(JadwalDistribusiRepository j,SekolahRepository s,PengirimanRepository p,RiwayatStatusPengirimanRepository r,Mbg1Client m){jadwalRepo=j;sekolahRepo=s;pengirimanRepo=p;riwayatRepo=r;mbg1Client=m;}
 @Transactional(readOnly=true) public List<PengirimanView> bySchedule(String id){JadwalDistribusi j=requireSchedule(id);DataScope.requireSchedule(ActorContext.require(),j);return pengirimanRepo.findByJadwal_IdOrderByCreatedAtAsc(id).stream().filter(p->DataScope.canAccessShipment(ActorContext.require(),p)).map(PengirimanView::from).toList();}
 @Transactional public PengirimanView create(String jadwalId,AlokasiPayload payload){
  JadwalDistribusi j=requireSchedule(jadwalId);DataScope.requireSchedule(ActorContext.require(),j);draft(j);
  Sekolah s=sekolahRepo.findById(payload.sekolahId()).orElseThrow(()->new NoSuchElementException("Sekolah tidak ditemukan"));
  if(s.getStatus()!=StatusSekolah.AKTIF)throw new IllegalStateException("Sekolah nonaktif tidak dapat menerima alokasi");
  if(s.getDapur()==null||!s.getDapur().getId().equals(j.getDapur().getId())||s.getKebutuhanPorsiHarian()==null)throw new IllegalStateException("Sekolah belum ditugaskan ke dapur pada jadwal ini");
  String menuId=menuId(s.getId(),s.getJenjang(),j.getTanggalDistribusi());
  if(menuId==null)throw new IllegalStateException("Menu Siklus DISETUJUI untuk sekolah "+s.getNamaSekolah()+" belum tersedia");
  if(pengirimanRepo.existsByJadwal_IdAndSekolah_IdAndStatusNot(jadwalId,s.getId(),StatusPengiriman.DIBATALKAN))throw new IllegalStateException("Sekolah sudah memiliki alokasi pada jadwal ini");
  if(payload.jumlahPorsiDikirim()<s.getKebutuhanPorsiHarian())throw new IllegalArgumentException("Jumlah porsi tidak boleh kurang dari kebutuhan harian sekolah");
  if(j.getTotalPorsiDialokasikan()+payload.jumlahPorsiDikirim()>j.getTotalPorsiTersedia())throw new IllegalStateException("Jumlah porsi melebihi sisa porsi jadwal");
  Pengiriman p=new Pengiriman();p.setId(nextId("PGR",pengirimanRepo));p.setJadwal(j);p.setSekolah(s);p.setDapurId(j.getDapur().getId());p.setNamaDapur(j.getDapur().getNamaDapur());p.setMenuSiklusId(menuId);p.setKebutuhanPorsi(s.getKebutuhanPorsiHarian());p.setJumlahPorsiDikirim(payload.jumlahPorsiDikirim());p.setStatus(StatusPengiriman.DIJADWALKAN);
  pengirimanRepo.save(p);j.setTotalPorsiDialokasikan(j.getTotalPorsiDialokasikan()+p.getJumlahPorsiDikirim());record(p,null,StatusPengiriman.DIJADWALKAN,"Alokasi dibuat");return PengirimanView.from(p);
 }
 @Transactional public PengirimanView changeAmount(String id,int amount){
  Pengiriman p=requireShipment(id);DataScope.requireShipment(ActorContext.require(),p);JadwalDistribusi j=p.getJadwal();draft(j);
  if(p.getStatus()!=StatusPengiriman.DIJADWALKAN)throw new IllegalStateException("Hanya alokasi yang masih Dijadwalkan yang dapat diubah");
  if(amount<p.getKebutuhanPorsi())throw new IllegalArgumentException("Jumlah porsi tidak boleh kurang dari snapshot kebutuhan sekolah");
  int total=j.getTotalPorsiDialokasikan()-p.getJumlahPorsiDikirim()+amount;
  if(total>j.getTotalPorsiTersedia())throw new IllegalStateException("Total alokasi setelah perubahan melebihi porsi tersedia");
  j.setTotalPorsiDialokasikan(total);p.setJumlahPorsiDikirim(amount);return PengirimanView.from(p);
 }
 @Transactional public PengirimanView cancel(String id,String reason){
  Pengiriman p=requireShipment(id);DataScope.requireShipment(ActorContext.require(),p);draft(p.getJadwal());
  if(p.getStatus()!=StatusPengiriman.DIJADWALKAN)throw new IllegalStateException("Hanya alokasi Dijadwalkan yang dapat dibatalkan");
  String note=reason==null||reason.isBlank()?"Alokasi dibatalkan":reason;
  p.setStatus(StatusPengiriman.DIBATALKAN);p.getJadwal().setTotalPorsiDialokasikan(p.getJadwal().getTotalPorsiDialokasikan()-p.getJumlahPorsiDikirim());record(p,StatusPengiriman.DIJADWALKAN,StatusPengiriman.DIBATALKAN,note);return PengirimanView.from(p);
 }
 @Transactional public PengirimanView removeDraftAllocation(String id){return cancel(id,"Alokasi dilepas dari jadwal Draf");}
 @Transactional public GenerateAlokasiView generate(String id){
  JadwalDistribusi j=requireSchedule(id);DataScope.requireSchedule(ActorContext.require(),j);draft(j);List<Sekolah> active=sekolahRepo.findByDapur_IdAndStatus(j.getDapur().getId(),StatusSekolah.AKTIF).stream().filter(s->s.getKebutuhanPorsiHarian()!=null).toList();
  List<Sekolah> unassigned=active.stream().filter(s->!pengirimanRepo.existsByJadwal_IdAndSekolah_IdAndStatusNot(id,s.getId(),StatusPengiriman.DIBATALKAN)).toList();
  int needed=unassigned.stream().mapToInt(Sekolah::getKebutuhanPorsiHarian).sum();int remaining=j.getTotalPorsiTersedia()-j.getTotalPorsiDialokasikan();
  if(needed>remaining)throw new IllegalStateException("Sisa porsi tidak mencukupi. Kekurangan "+(needed-remaining)+" porsi; tidak ada alokasi yang dibuat");
  Map<String,String> menus=new HashMap<>();
  for(Sekolah s:unassigned){String approved=menuId(s.getId(),s.getJenjang(),j.getTanggalDistribusi());if(approved==null)throw new IllegalStateException("Menu Siklus DISETUJUI untuk sekolah "+s.getNamaSekolah()+" belum tersedia");menus.put(s.getId(),approved);}
  List<PengirimanView> created=new ArrayList<>();
  for(Sekolah s:unassigned){Pengiriman p=new Pengiriman();p.setId(nextId("PGR",pengirimanRepo));p.setJadwal(j);p.setSekolah(s);p.setDapurId(j.getDapur().getId());p.setNamaDapur(j.getDapur().getNamaDapur());p.setMenuSiklusId(menus.get(s.getId()));p.setKebutuhanPorsi(s.getKebutuhanPorsiHarian());p.setJumlahPorsiDikirim(s.getKebutuhanPorsiHarian());p.setStatus(StatusPengiriman.DIJADWALKAN);pengirimanRepo.save(p);record(p,null,StatusPengiriman.DIJADWALKAN,"Alokasi dibuat otomatis");created.add(PengirimanView.from(p));}
  j.setTotalPorsiDialokasikan(j.getTotalPorsiDialokasikan()+needed);return new GenerateAlokasiView(created,j.getTotalPorsiDialokasikan());
 }
 private void record(Pengiriman p,StatusPengiriman before,StatusPengiriman after,String note){RiwayatStatusPengiriman r=new RiwayatStatusPengiriman();r.setId(nextId("RSP",riwayatRepo));r.setPengiriman(p);r.setStatusSebelumnya(before);r.setStatusBaru(after);r.setKeterangan(note);var actor=ActorContext.current();r.setDilakukanOleh(actor==null?"SISTEM":actor.id());r.setNamaPelaku(actor==null?"SISTEM":actor.name());r.setRolePengubah(actor==null?"SISTEM":actor.role());r.setSumber(actor==null?"SISTEM":"MANUAL");riwayatRepo.save(r);}
 private void draft(JadwalDistribusi j){if(j.getStatus()!=StatusJadwal.DRAF)throw new IllegalStateException("Jadwal harus berstatus Draf untuk mengelola alokasi");}
 private JadwalDistribusi requireSchedule(String id){return jadwalRepo.findById(id).orElseThrow(()->new NoSuchElementException("Jadwal distribusi tidak ditemukan"));}
 private Pengiriman requireShipment(String id){return pengirimanRepo.findById(id).orElseThrow(()->new NoSuchElementException("Pengiriman tidak ditemukan"));}
 private String nextId(String prefix,org.springframework.data.repository.CrudRepository<?,String> repo){String id;do{id=prefix+String.format("%04d",new Random().nextInt(10000));}while(repo.existsById(id));return id;}
 private String menuId(String schoolId,String schoolLevel,java.time.LocalDate date){return mbg1Client.getApprovedMenus(schoolId,schoolLevel,date).stream().map(row->row.get("id")).filter(java.util.Objects::nonNull).map(Object::toString).min(String::compareTo).orElse(null);}
}

