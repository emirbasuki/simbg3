package id.ac.ui.cs.apap.simbg3.service;

import id.ac.ui.cs.apap.simbg3.api.ApiException;
import id.ac.ui.cs.apap.simbg3.dto.*;
import id.ac.ui.cs.apap.simbg3.model.*;
import id.ac.ui.cs.apap.simbg3.repository.*;
import id.ac.ui.cs.apap.simbg3.security.Actor;
import id.ac.ui.cs.apap.simbg3.security.ActorContext;
import id.ac.ui.cs.apap.simbg3.security.DataScope;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.*;
import java.util.*;

@Service
public class PengirimanService {
 private static final ZoneId JAKARTA = ZoneId.of("Asia/Jakarta");
 private final PengirimanRepository pengirimanRepo;private final JadwalDistribusiRepository jadwalRepo;private final KurirRepository kurirRepo;private final RiwayatStatusPengirimanRepository historyRepo;
 public PengirimanService(PengirimanRepository p,JadwalDistribusiRepository j,KurirRepository k,RiwayatStatusPengirimanRepository h){pengirimanRepo=p;jadwalRepo=j;kurirRepo=k;historyRepo=h;}
 @Transactional(readOnly=true) public List<PengirimanView> all(){var actor=ActorContext.require();return pengirimanRepo.findAllByOrderByJadwal_TanggalDistribusiDesc().stream().filter(p->DataScope.canAccessShipment(actor,p)).map(PengirimanView::from).toList();}
 @Transactional(readOnly=true) public PengirimanDetailView get(String id){Pengiriman p=require(id);DataScope.requireShipment(ActorContext.require(),p);return PengirimanDetailView.from(p,historyRepo.findByPengiriman_IdOrderByTanggalPerubahanAsc(id));}
 @Transactional(readOnly=true) public PengirimanMutationView getMutationView(String id){Pengiriman p=require(id);DataScope.requireShipment(ActorContext.require(),p);return PengirimanMutationView.from(p,historyRepo.findByPengiriman_IdOrderByTanggalPerubahanAsc(id));}
 @Transactional(readOnly=true) public List<PengirimanView> waiting(){var actor=ActorContext.require();return pengirimanRepo.findByStatusOrderByBatasWaktuTibaAsc(StatusPengiriman.DALAM_PERJALANAN).stream().filter(p->DataScope.canAccessShipment(actor,p)).map(PengirimanView::from).toList();}
 @Transactional(readOnly=true) public RingkasanKonfirmasiView checkConfirmation(String rawId,String rawCode){
  if(rawId==null||rawId.isBlank()||rawCode==null||rawCode.isBlank())throw invalidConfirmationCode();
  Pengiriman p=pengirimanRepo.findById(rawId.trim()).orElseThrow(this::invalidConfirmationCode);
  Actor actor=ActorContext.require();
  if(!"OPERATOR_SEKOLAH".equals(actor.role())||!DataScope.canAccessShipment(actor,p))throw invalidConfirmationCode();
  if(p.getStatus()!=StatusPengiriman.DALAM_PERJALANAN)throw new IllegalStateException("Pengiriman sudah dikonfirmasi atau tidak berstatus Dalam Perjalanan");
  if(p.getKodeKonfirmasi()==null||!p.getKodeKonfirmasi().equals(rawCode.trim().toUpperCase(Locale.ROOT)))throw invalidConfirmationCode();
  return new RingkasanKonfirmasiView(p.getId(),p.getSekolah().getNamaSekolah(),p.getJadwal().getDapur().getNamaDapur(),p.getKurir().getNama(),p.getJumlahPorsiDikirim(),p.getWaktuBerangkat(),p.getBatasWaktuTiba());
 }
 @Transactional public PengirimanDetailView dispatch(String id,KeberangkatanPayload body){
  Pengiriman p=require(id);DataScope.requireShipment(ActorContext.require(),p);if(p.getStatus()!=StatusPengiriman.DIJADWALKAN)throw new IllegalStateException("Hanya pengiriman Dijadwalkan yang dapat diberangkatkan");
  if(p.getJadwal().getStatus()!=StatusJadwal.FINAL)throw new IllegalStateException("Jadwal harus difinalkan sebelum pengiriman diberangkatkan");
  OffsetDateTime departure = body.waktuBerangkat().atZoneSameInstant(JAKARTA).toOffsetDateTime();
  if(!departure.toLocalDate().equals(p.getJadwal().getTanggalDistribusi()))throw new IllegalArgumentException("Waktu berangkat harus berada pada tanggal distribusi");
  Kurir courier=kurirRepo.findById(body.kurirId()).orElseThrow(()->new NoSuchElementException("Kurir tidak ditemukan"));
  p.setKurir(courier);p.setWaktuBerangkat(departure);p.setBatasWaktuTiba(departure.plusMinutes(240));p.setKodeKonfirmasi(newConfirmationCode());
  StatusPengiriman before=p.getStatus();p.setStatus(StatusPengiriman.DALAM_PERJALANAN);record(p,before,p.getStatus(),"Diberangkatkan bersama kurir "+courier.getId());return get(id);
 }
 @Transactional public PengirimanDetailView fail(String id,String reason){
  Pengiriman p=require(id);DataScope.requireShipment(ActorContext.require(),p);if(p.getStatus()!=StatusPengiriman.DALAM_PERJALANAN)throw new IllegalStateException("Hanya pengiriman Dalam Perjalanan yang dapat ditandai Gagal");
  if(reason==null||reason.isBlank())throw new IllegalArgumentException("Alasan gagal wajib diisi");
  StatusPengiriman before=p.getStatus();p.setStatus(StatusPengiriman.GAGAL);p.setJumlahPorsiDiterima(0);p.setCatatanPenerimaan(reason);p.setNamaPenerimaSekolah("Petugas distribusi");record(p,before,p.getStatus(),reason);checkScheduleComplete(p.getJadwal());return get(id);
 }
 @Transactional public PengirimanDetailView confirm(KonfirmasiPayload body){
  if(body.id()==null||body.id().isBlank()||body.kodeKonfirmasi()==null||body.kodeKonfirmasi().isBlank())throw invalidConfirmationCode();
  Pengiriman p=pengirimanRepo.findById(body.id().trim()).orElseThrow(this::invalidConfirmationCode);
  Actor actor=ActorContext.require();
  if(!"OPERATOR_SEKOLAH".equals(actor.role())||!DataScope.canAccessShipment(actor,p))throw invalidConfirmationCode();
  if(p.getStatus()!=StatusPengiriman.DALAM_PERJALANAN)throw new IllegalStateException("Pengiriman tidak sedang menunggu konfirmasi");
  if(p.getKodeKonfirmasi()==null||!p.getKodeKonfirmasi().equals(body.kodeKonfirmasi().trim().toUpperCase(Locale.ROOT)))throw invalidConfirmationCode();
  OffsetDateTime receivedAt = body.waktuDiterima().atZoneSameInstant(JAKARTA).toOffsetDateTime();
  if(receivedAt.isBefore(p.getWaktuBerangkat()))throw new IllegalArgumentException("Waktu diterima tidak boleh sebelum waktu berangkat");
  p.setWaktuDiterima(receivedAt);StatusPengiriman before=p.getStatus();
  if(receivedAt.isAfter(p.getBatasWaktuTiba())){
   String recipient=body.namaPenerimaSekolah()==null||body.namaPenerimaSekolah().isBlank()?actor.name():body.namaPenerimaSekolah();
   p.setStatus(StatusPengiriman.KEDALUWARSA);p.setJumlahPorsiDiterima(0);p.setKondisiPenerimaan(null);p.setNamaPenerimaSekolah(recipient);p.setCatatanPenerimaan(body.catatanPenerimaan());
   long mins=Duration.between(p.getWaktuBerangkat(),receivedAt).toMinutes();record(p,before,p.getStatus(),"Diterima "+mins+" menit setelah berangkat, melewati batas waktu 240 menit");
  } else {
   String recipient=body.namaPenerimaSekolah()==null||body.namaPenerimaSekolah().isBlank()?actor.name():body.namaPenerimaSekolah();
   if(body.jenisKonfirmasi()==null)throw new IllegalArgumentException("Jenis konfirmasi wajib diisi");
   KondisiPenerimaan condition;
   try{condition=KondisiPenerimaan.valueOf(body.kondisiPenerimaan());}catch(Exception e){throw new IllegalArgumentException("Kondisi penerimaan tidak valid");}
   p.setKondisiPenerimaan(condition);p.setNamaPenerimaSekolah(recipient);p.setCatatanPenerimaan(body.catatanPenerimaan());
   if(body.jenisKonfirmasi().equalsIgnoreCase("TOLAK")){
    if(body.catatanPenerimaan()==null||body.catatanPenerimaan().isBlank())throw new IllegalArgumentException("Catatan wajib diisi untuk penolakan");
    p.setJumlahPorsiDiterima(0);p.setStatus(StatusPengiriman.DITOLAK);
   } else if(body.jenisKonfirmasi().equalsIgnoreCase("TERIMA")){
    Integer received=body.jumlahPorsiDiterima();if(received==null||received<1||received>p.getJumlahPorsiDikirim())throw new IllegalArgumentException("Jumlah diterima harus dari 1 sampai jumlah porsi dikirim");
    if(condition==KondisiPenerimaan.RUSAK)throw new IllegalArgumentException("Kondisi Rusak hanya dapat digunakan untuk penolakan");
    if(received<p.getJumlahPorsiDikirim()&&(body.catatanPenerimaan()==null||body.catatanPenerimaan().isBlank()))throw new IllegalArgumentException("Catatan wajib diisi untuk penerimaan sebagian");
    p.setJumlahPorsiDiterima(received);p.setStatus(received==p.getJumlahPorsiDikirim()?StatusPengiriman.DITERIMA:StatusPengiriman.DITERIMA_SEBAGIAN);
   } else throw new IllegalArgumentException("Jenis konfirmasi harus TERIMA atau TOLAK");
   record(p,before,p.getStatus(),body.catatanPenerimaan()==null?"Penerimaan dikonfirmasi":body.catatanPenerimaan());
  }
  checkScheduleComplete(p.getJadwal());return get(p.getId());
 }
 private ApiException invalidConfirmationCode(){return new ApiException(HttpStatus.BAD_REQUEST,"ID pengiriman atau kode konfirmasi tidak valid");}
 private void checkScheduleComplete(JadwalDistribusi j){
  List<Pengiriman> shipments=pengirimanRepo.findByJadwal_IdAndStatusNot(j.getId(),StatusPengiriman.DIBATALKAN);
  if(!shipments.isEmpty()&&shipments.stream().allMatch(p->p.getStatus()!=StatusPengiriman.DIJADWALKAN&&p.getStatus()!=StatusPengiriman.DALAM_PERJALANAN))j.setStatus(StatusJadwal.SELESAI);
 }
 private void record(Pengiriman p,StatusPengiriman before,StatusPengiriman after,String note){RiwayatStatusPengiriman r=new RiwayatStatusPengiriman();r.setId(nextId());r.setPengiriman(p);r.setStatusSebelumnya(before);r.setStatusBaru(after);r.setKeterangan(note);Actor actor=ActorContext.current();r.setDilakukanOleh(actor==null?"SISTEM":actor.id());r.setNamaPelaku(actor==null?"SISTEM":actor.name());r.setRolePengubah(actor==null?"SISTEM":actor.role());r.setSumber(actor==null?"SISTEM":"MANUAL");historyRepo.save(r);}
 private String nextId(){String id;do{id="RSP"+String.format("%04d",new Random().nextInt(10000));}while(historyRepo.existsById(id));return id;}
 private String newConfirmationCode(){String alphabet="ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";Random random=new Random();StringBuilder s=new StringBuilder();for(int i=0;i<6;i++)s.append(alphabet.charAt(random.nextInt(alphabet.length())));return s.toString();}
 private Pengiriman require(String id){return pengirimanRepo.findById(id).orElseThrow(()->new NoSuchElementException("Pengiriman tidak ditemukan"));}
}

