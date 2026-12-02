package id.ac.ui.cs.apap.simbg3.service;

import id.ac.ui.cs.apap.simbg3.dto.*;
import id.ac.ui.cs.apap.simbg3.model.*;
import id.ac.ui.cs.apap.simbg3.repository.PengirimanRepository;
import id.ac.ui.cs.apap.simbg3.security.ActorContext;
import id.ac.ui.cs.apap.simbg3.security.DataScope;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Month;
import java.time.format.TextStyle;
import java.util.*;

@Service
public class StatistikService {
    private final PengirimanRepository repo;

    public StatistikService(PengirimanRepository r) {
        repo = r;
    }

    @Transactional(readOnly = true)
    public StatistikView get(String period, int year) {
        String p = period == null ? "" : period.toUpperCase(Locale.ROOT);
        if (!p.equals("BULANAN") && !p.equals("KUARTAL"))
            throw new IllegalArgumentException("period harus BULANAN atau KUARTAL");
        if (year < 1 || year > 9999)
            throw new IllegalArgumentException("year bukan tahun yang valid");
        int count = p.equals("BULANAN") ? 12 : 4;
        long[][] values = new long[count][6];
        var actor = ActorContext.require();
        for (Pengiriman s : repo.findAll()) {
            if (!DataScope.canAccessShipment(actor, s)) continue;
            if (s.getJadwal().getTanggalDistribusi().getYear() != year) continue;
            int index =
                    p.equals("BULANAN")
                            ? s.getJadwal().getTanggalDistribusi().getMonthValue() - 1
                            : (s.getJadwal().getTanggalDistribusi().getMonthValue() - 1) / 3;
            int statIndex =
                    switch (s.getStatus()) {
                        case DITERIMA -> 0;
                        case DITERIMA_SEBAGIAN -> 1;
                        case DITOLAK -> 2;
                        case KEDALUWARSA -> 3;
                        case GAGAL -> 4;
                        default -> -1;
                    };
            if (statIndex < 0) continue;
            values[index][statIndex]++;
            int received =
                    s.getStatus() == StatusPengiriman.DITOLAK
                                    || s.getStatus() == StatusPengiriman.KEDALUWARSA
                                    || s.getStatus() == StatusPengiriman.GAGAL
                            ? 0
                            : (s.getJumlahPorsiDiterima() == null ? 0 : s.getJumlahPorsiDiterima());
            values[index][5] += Math.max(0, s.getJumlahPorsiDikirim() - received);
        }
        List<StatistikItem> items = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            String label =
                    p.equals("BULANAN")
                            ? Month.of(i + 1)
                                    .getDisplayName(TextStyle.FULL, Locale.forLanguageTag("id-ID"))
                            : "Kuartal " + (i + 1);
            long[] v = values[i];
            items.add(new StatistikItem(label, v[0], v[1], v[2], v[3], v[4], v[5]));
        }
        return new StatistikView(p, year, items);
    }
}
