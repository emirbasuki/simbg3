package id.ac.ui.cs.apap.simbg3.service;

import id.ac.ui.cs.apap.simbg3.api.ApiException;
import id.ac.ui.cs.apap.simbg3.dto.InternalRealizationGroupView;
import id.ac.ui.cs.apap.simbg3.dto.InternalRealizationView;
import id.ac.ui.cs.apap.simbg3.model.Pengiriman;
import id.ac.ui.cs.apap.simbg3.model.StatusPengiriman;
import id.ac.ui.cs.apap.simbg3.repository.PengirimanRepository;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InternalRealizationService {
    private static final List<StatusPengiriman> FINAL = List.of(StatusPengiriman.DITERIMA,
            StatusPengiriman.DITERIMA_SEBAGIAN, StatusPengiriman.DITOLAK,
            StatusPengiriman.KEDALUWARSA, StatusPengiriman.GAGAL);
    private final PengirimanRepository repository;
    public InternalRealizationService(PengirimanRepository repository) { this.repository = repository; }

    @Transactional(readOnly = true)
    public InternalRealizationView calculate(String groupBy, LocalDate from, LocalDate to, String kitchenId, String schoolId) {
        String group = groupBy == null ? "SEKOLAH" : groupBy.toUpperCase(Locale.ROOT);
        if (!List.of("SEKOLAH", "DAPUR", "BULAN").contains(group))
            throw new ApiException(HttpStatus.BAD_REQUEST, "groupBy harus SEKOLAH, DAPUR, atau BULAN");
        if (from != null && to != null && from.isAfter(to))
            throw new ApiException(HttpStatus.BAD_REQUEST, "Parameter dari tidak boleh setelah sampai");
        Map<String,List<Pengiriman>> grouped = new LinkedHashMap<>();
        for (Pengiriman shipment : repository.findAll()) {
            LocalDate date = shipment.getJadwal().getTanggalDistribusi();
            String dapur = shipment.getDapurId() != null ? shipment.getDapurId() : shipment.getJadwal().getDapur().getId();
            if (!FINAL.contains(shipment.getStatus()) || (from != null && date.isBefore(from)) || (to != null && date.isAfter(to))
                    || (kitchenId != null && !kitchenId.equals(dapur))
                    || (schoolId != null && !schoolId.equals(shipment.getSekolah().getId()))) continue;
            String key = switch (group) {
                case "DAPUR" -> dapur;
                case "BULAN" -> "%04d-%02d".formatted(date.getYear(), date.getMonthValue());
                default -> shipment.getSekolah().getId();
            };
            grouped.computeIfAbsent(key, ignored -> new java.util.ArrayList<>()).add(shipment);
        }
        List<InternalRealizationGroupView> items = grouped.entrySet().stream().map(entry -> summarize(group, entry.getKey(), entry.getValue())).toList();
        int count=items.stream().mapToInt(InternalRealizationGroupView::totalPengiriman).sum();
        int sent=items.stream().mapToInt(InternalRealizationGroupView::porsiDikirim).sum();
        int received=items.stream().mapToInt(InternalRealizationGroupView::porsiDiterima).sum();
        int wasted=items.stream().mapToInt(InternalRealizationGroupView::porsiTerbuang).sum();
        return new InternalRealizationView(group,from,to,count,sent,received,wasted,items);
    }

    private InternalRealizationGroupView summarize(String group,String key,List<Pengiriman> rows) {
        int sent=rows.stream().mapToInt(row->value(row.getJumlahPorsiDikirim())).sum();
        int received=rows.stream().mapToInt(this::received).sum();
        int wasted=rows.stream().mapToInt(row->Math.max(0,value(row.getJumlahPorsiDikirim())-received(row))).sum();
        Pengiriman first=rows.getFirst();
        String name=switch(group) {
            case "DAPUR" -> first.getNamaDapur()!=null?first.getNamaDapur():first.getJadwal().getDapur().getNamaDapur();
            case "BULAN" -> first.getJadwal().getTanggalDistribusi().getMonth().getDisplayName(TextStyle.FULL,Locale.forLanguageTag("id-ID"))+
                    " "+first.getJadwal().getTanggalDistribusi().getYear();
            default -> first.getSekolah().getNamaSekolah();
        };
        return new InternalRealizationGroupView(key,name,rows.size(),sent,received,wasted);
    }
    private int received(Pengiriman row) {
        if (row.getStatus()==StatusPengiriman.GAGAL||row.getStatus()==StatusPengiriman.KEDALUWARSA||row.getStatus()==StatusPengiriman.DITOLAK) return 0;
        return value(row.getJumlahPorsiDiterima());
    }
    private int value(Integer value) { return value==null?0:value; }
}
