package id.ac.ui.cs.apap.simbg3.service;

import id.ac.ui.cs.apap.simbg3.dto.*;
import id.ac.ui.cs.apap.simbg3.model.*;
import id.ac.ui.cs.apap.simbg3.repository.*;
import id.ac.ui.cs.apap.simbg3.client.Mbg1Client;
import id.ac.ui.cs.apap.simbg3.security.ActorContext;
import id.ac.ui.cs.apap.simbg3.security.DataScope;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.*;
import java.util.*;

@Service
public class JadwalService {
    private final JadwalDistribusiRepository jadwalRepo; private final DapurRepository dapurRepo; private final SekolahRepository sekolahRepo;
    private final PengirimanRepository pengirimanRepo; private final RiwayatStatusPengirimanRepository riwayatRepo; private final Mbg1Client mbg1Client;
    public JadwalService(JadwalDistribusiRepository j,DapurRepository d,SekolahRepository s,PengirimanRepository p,RiwayatStatusPengirimanRepository r,Mbg1Client m){jadwalRepo=j;dapurRepo=d;sekolahRepo=s;pengirimanRepo=p;riwayatRepo=r;mbg1Client=m;}
    @Transactional(readOnly=true) public List<JadwalListItemView> all(String status,String dapurId,LocalDate from,LocalDate to,String q){
        var actor=ActorContext.require();return jadwalRepo.findAllByOrderByTanggalDistribusiDesc().stream()
            .filter(j->DataScope.canAccessSchedule(actor,j))
            .filter(j->dapurId==null||dapurId.equals(j.getDapur().getId()))
            .filter(j->status==null||status.equalsIgnoreCase(j.getStatus().name()))
            .filter(j->from==null||!j.getTanggalDistribusi().isBefore(from))
            .filter(j->to==null||!j.getTanggalDistribusi().isAfter(to))
            .filter(j->q==null||q.isBlank()||j.getId().toLowerCase(Locale.ROOT).contains(q.toLowerCase(Locale.ROOT))||j.getDapur().getNamaDapur().toLowerCase(Locale.ROOT).contains(q.toLowerCase(Locale.ROOT)))
            .map(j->{int count=(int)pengirimanRepo.findByJadwal_IdAndStatusNot(j.getId(),StatusPengiriman.DIBATALKAN).size();return JadwalListItemView.from(j,count);}).toList();
    }
    @Transactional(readOnly=true) public JadwalView get(String id){JadwalDistribusi j=require(id);DataScope.requireSchedule(ActorContext.require(),j);return JadwalView.from(j);}
    @Transactional(readOnly=true) public JadwalDetailView detail(String id){
        JadwalDistribusi j=require(id);DataScope.requireSchedule(ActorContext.require(),j);
        List<Pengiriman> rows=pengirimanRepo.findByJadwal_IdAndStatusNot(id,StatusPengiriman.DIBATALKAN);
        Set<String> allocated=rows.stream().map(row->row.getSekolah().getId()).collect(java.util.stream.Collectors.toSet());
        List<SekolahView> missing=sekolahRepo.findByDapur_IdAndStatus(j.getDapur().getId(),StatusSekolah.AKTIF).stream()
            .filter(s->!allocated.contains(s.getId())).map(SekolahView::from).toList();
        int total=j.getTotalPorsiTersedia()==null?0:j.getTotalPorsiTersedia();int used=j.getTotalPorsiDialokasikan()==null?0:j.getTotalPorsiDialokasikan();
        return new JadwalDetailView(j.getId(),j.getTanggalDistribusi(),DapurView.from(j.getDapur()),total,used,Math.max(0,total-used),rows.size(),j.getStatus().name(),j.getAlasanPembatalan(),rows.stream().map(PengirimanView::from).toList(),missing);
    }
    @Transactional public JadwalView create(JadwalPayload p){
        Dapur d=dapurRepo.findById(p.dapurId()).orElseThrow(()->new NoSuchElementException("Dapur tidak ditemukan"));
        if(!"AKTIF".equalsIgnoreCase(d.getStatus()))throw new IllegalStateException("Dapur Nonaktif tidak dapat dijadwalkan");
        if(!DataScope.canAccessKitchen(ActorContext.require(),d.getId()))throw DataScope.forbidden();
        if(p.tanggalDistribusi().isBefore(LocalDate.now(ZoneId.of("Asia/Jakarta")))) throw new IllegalArgumentException("Tanggal distribusi tidak boleh di masa lalu");
        if(p.totalPorsiTersedia()>d.getKapasitasProduksiHarian()) throw new IllegalArgumentException("Porsi tersedia melebihi kapasitas produksi dapur");
        if(jadwalRepo.existsByDapur_IdAndTanggalDistribusiAndStatusNot(d.getId(),p.tanggalDistribusi(),StatusJadwal.DIBATALKAN)) throw new IllegalStateException("Dapur sudah memiliki jadwal aktif pada tanggal tersebut");
        requireApprovedMenuForKitchen(d.getId(), p.tanggalDistribusi());
        JadwalDistribusi j=new JadwalDistribusi();j.setId(nextId("JDL",jadwalRepo));j.setDapur(d);j.setTanggalDistribusi(p.tanggalDistribusi());j.setTotalPorsiTersedia(p.totalPorsiTersedia());j.setTotalPorsiDialokasikan(0);j.setStatus(StatusJadwal.DRAF);
        return JadwalView.from(jadwalRepo.save(j));
    }
    @Transactional public JadwalView update(String id,Integer total){
        JadwalDistribusi j=require(id); DataScope.requireSchedule(ActorContext.require(),j); assertDraft(j);
        if(total==null||total<=0) throw new IllegalArgumentException("totalPorsiTersedia harus lebih dari 0");
        if(total>j.getDapur().getKapasitasProduksiHarian()) throw new IllegalArgumentException("Porsi tersedia melebihi kapasitas produksi dapur");
        if(total<j.getTotalPorsiDialokasikan()) throw new IllegalArgumentException("Porsi tersedia tidak boleh kurang dari jumlah yang sudah dialokasikan");
        j.setTotalPorsiTersedia(total);return JadwalView.from(j);
    }
    @Transactional public JadwalView finalizeSchedule(String id){
        JadwalDistribusi j=require(id);DataScope.requireSchedule(ActorContext.require(),j);assertDraft(j);
        List<Sekolah> active=sekolahRepo.findByDapur_IdAndStatus(j.getDapur().getId(),StatusSekolah.AKTIF).stream().filter(s->s.getDapur()!=null&&s.getKebutuhanPorsiHarian()!=null).toList();
        if(active.isEmpty()) throw new IllegalStateException("Jadwal memerlukan setidaknya satu sekolah aktif");
        List<Pengiriman> allocated=pengirimanRepo.findByJadwal_IdAndStatusNot(id,StatusPengiriman.DIBATALKAN);
        Set<String> schoolIds=new HashSet<>(); allocated.forEach(p->schoolIds.add(p.getSekolah().getId()));
        List<String> missing=active.stream().filter(s->!schoolIds.contains(s.getId())).map(Sekolah::getNamaSekolah).toList();
        if(!missing.isEmpty()) throw new IllegalStateException("Belum teralokasi: "+String.join(", ",missing));
        if(allocated.isEmpty()) throw new IllegalStateException("Jadwal harus memiliki minimal satu pengiriman");
        List<String> invalidMenus=new ArrayList<>();
        for(Pengiriman shipment:allocated){
            boolean approved=mbg1Client.getApprovedMenus(shipment.getSekolah().getId(),shipment.getSekolah().getJenjang(),j.getTanggalDistribusi()).stream()
                    .anyMatch(menu->Objects.equals(String.valueOf(menu.get("id")),shipment.getMenuSiklusId()));
            if(!approved)invalidMenus.add(shipment.getSekolah().getNamaSekolah());
        }
        if(!invalidMenus.isEmpty())throw new IllegalStateException("Menu Siklus tidak lagi DISETUJUI untuk sekolah: "+String.join(", ",invalidMenus));
        j.setStatus(StatusJadwal.FINAL);return JadwalView.from(j);
    }
    @Transactional public JadwalView cancel(String id,String reason){
        JadwalDistribusi j=require(id);DataScope.requireSchedule(ActorContext.require(),j);
        if(j.getStatus()!=StatusJadwal.DRAF&&j.getStatus()!=StatusJadwal.FINAL)throw new IllegalStateException("Jadwal ini tidak dapat dibatalkan");
        if(reason==null||reason.isBlank())throw new IllegalArgumentException("Alasan pembatalan wajib diisi");
        if(pengirimanRepo.existsByJadwal_IdAndStatusIn(id,List.of(StatusPengiriman.DALAM_PERJALANAN,StatusPengiriman.DITERIMA,StatusPengiriman.DITERIMA_SEBAGIAN,StatusPengiriman.DITOLAK,StatusPengiriman.KEDALUWARSA,StatusPengiriman.GAGAL)))
            throw new IllegalStateException("Jadwal tidak dapat dibatalkan karena sudah ada pengiriman yang diberangkatkan");
        for(Pengiriman p:pengirimanRepo.findByJadwal_IdAndStatusNot(id,StatusPengiriman.DIBATALKAN)){
            StatusPengiriman previous=p.getStatus();p.setStatus(StatusPengiriman.DIBATALKAN);record(p,previous,StatusPengiriman.DIBATALKAN,"Dibatalkan otomatis karena jadwal dibatalkan");
        }
        j.setTotalPorsiDialokasikan(0);j.setStatus(StatusJadwal.DIBATALKAN);j.setAlasanPembatalan(reason);return JadwalView.from(j);
    }
    @Transactional public ScheduleCopyView copySchedule(String sourceId,LocalDate newDate){
        JadwalDistribusi source=require(sourceId);DataScope.requireSchedule(ActorContext.require(),source);
        if(newDate==null||newDate.isBefore(LocalDate.now(ZoneId.of("Asia/Jakarta"))))throw new IllegalArgumentException("Tanggal distribusi tidak boleh di masa lalu");
        if(jadwalRepo.existsByDapur_IdAndTanggalDistribusiAndStatusNot(source.getDapur().getId(),newDate,StatusJadwal.DIBATALKAN))throw new IllegalStateException("Dapur sudah memiliki jadwal aktif pada tanggal tersebut");
        requireApprovedMenuForKitchen(source.getDapur().getId(),newDate);
        record Candidate(Sekolah school,int amount,String menuId){}
        List<Candidate> candidates=new ArrayList<>();List<SkippedSchoolView> skipped=new ArrayList<>();
        for(Pengiriman old:pengirimanRepo.findByJadwal_IdOrderByCreatedAtAsc(sourceId)){
            if(old.getStatus()==StatusPengiriman.DIBATALKAN)continue;
            Sekolah school=old.getSekolah();
            if(school.getStatus()!=StatusSekolah.AKTIF){skipped.add(new SkippedSchoolView(school.getId(),"Sekolah NONAKTIF"));continue;}
            if(school.getDapur()==null||!source.getDapur().getId().equals(school.getDapur().getId())){skipped.add(new SkippedSchoolView(school.getId(),"Sekolah pindah dapur atau belum ditugaskan"));continue;}
            if(school.getKebutuhanPorsiHarian()==null||school.getKebutuhanPorsiHarian()<=0){skipped.add(new SkippedSchoolView(school.getId(),"Kebutuhan porsi belum diisi"));continue;}
            String approvedMenu=menuId(school.getId(),school.getJenjang(),newDate);
            if(approvedMenu==null){skipped.add(new SkippedSchoolView(school.getId(),"Menu DISETUJUI tidak tersedia"));continue;}
            int reserve=Math.max(0,old.getJumlahPorsiDikirim()-old.getKebutuhanPorsi());
            candidates.add(new Candidate(school,school.getKebutuhanPorsiHarian()+reserve,approvedMenu));
        }
        int available=Math.min(value(source.getTotalPorsiTersedia()),value(source.getDapur().getKapasitasProduksiHarian()));
        int allocated=candidates.stream().mapToInt(Candidate::amount).sum();
        if(allocated>available)throw new IllegalStateException("Alokasi salinan melebihi kapasitas/porsi tersedia. Kekurangan "+(allocated-available)+" porsi");
        JadwalDistribusi copy=new JadwalDistribusi();copy.setId(nextId("JDL",jadwalRepo));copy.setDapur(source.getDapur());copy.setTanggalDistribusi(newDate);copy.setTotalPorsiTersedia(available);copy.setTotalPorsiDialokasikan(allocated);copy.setStatus(StatusJadwal.DRAF);jadwalRepo.save(copy);
        List<ScheduleCopyAllocationView> allocations=new ArrayList<>();
        for(Candidate candidate:candidates){Pengiriman shipment=new Pengiriman();shipment.setId(nextId("PGR",pengirimanRepo));shipment.setJadwal(copy);shipment.setSekolah(candidate.school());shipment.setDapurId(source.getDapur().getId());shipment.setNamaDapur(source.getDapur().getNamaDapur());shipment.setMenuSiklusId(candidate.menuId());shipment.setKebutuhanPorsi(candidate.school().getKebutuhanPorsiHarian());shipment.setJumlahPorsiDikirim(candidate.amount());shipment.setStatus(StatusPengiriman.DIJADWALKAN);pengirimanRepo.save(shipment);record(shipment,null,StatusPengiriman.DIJADWALKAN,"Alokasi disalin dari "+sourceId);allocations.add(new ScheduleCopyAllocationView(shipment.getId(),candidate.school().getId(),candidate.amount()));}
        return new ScheduleCopyView(copy.getId(),newDate,copy.getStatus(),copy.getTotalPorsiTersedia(),allocated,allocations,skipped);
    }
    private void record(Pengiriman p,StatusPengiriman previous,StatusPengiriman next,String note){RiwayatStatusPengiriman r=new RiwayatStatusPengiriman();r.setId(nextId("RSP",riwayatRepo));r.setPengiriman(p);r.setStatusSebelumnya(previous);r.setStatusBaru(next);r.setKeterangan(note);var actor=ActorContext.current();r.setDilakukanOleh(actor==null?"SISTEM":actor.id());r.setNamaPelaku(actor==null?"SISTEM":actor.name());r.setRolePengubah(actor==null?"SISTEM":actor.role());r.setSumber(actor==null?"SISTEM":"MANUAL");riwayatRepo.save(r);}
    private void assertDraft(JadwalDistribusi j){if(j.getStatus()!=StatusJadwal.DRAF)throw new IllegalStateException("Hanya jadwal berstatus Draf yang dapat diubah");}
    private String menuId(String schoolId,String schoolLevel,LocalDate date){return mbg1Client.getApprovedMenus(schoolId,schoolLevel,date).stream().map(row->row.get("id")).filter(Objects::nonNull).map(Object::toString).min(String::compareTo).orElse(null);}
    private int value(Integer value){return value==null?0:value;}
    private void requireApprovedMenuForKitchen(String kitchenId, LocalDate date){
        List<Sekolah> schools=sekolahRepo.findByDapur_IdAndStatus(kitchenId,StatusSekolah.AKTIF);
        boolean approved=schools.stream().anyMatch(school->!mbg1Client.getApprovedMenus(school.getId(),school.getJenjang(),date).isEmpty());
        if(!approved)throw new IllegalStateException("Menu Siklus DISETUJUI belum tersedia untuk dapur "+kitchenId+" pada tanggal "+date);
    }
    private JadwalDistribusi require(String id){return jadwalRepo.findById(id).orElseThrow(()->new NoSuchElementException("Jadwal distribusi tidak ditemukan"));}
    private String nextId(String prefix,org.springframework.data.repository.CrudRepository<?,String> repository){String id;do{id=prefix+String.format("%04d",new Random().nextInt(10000));}while(repository.existsById(id));return id;}
}

