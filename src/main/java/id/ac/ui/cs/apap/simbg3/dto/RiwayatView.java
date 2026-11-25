package id.ac.ui.cs.apap.simbg3.dto;

import id.ac.ui.cs.apap.simbg3.model.RiwayatStatusPengiriman;
import id.ac.ui.cs.apap.simbg3.model.StatusPengiriman;
import java.time.OffsetDateTime;

public record RiwayatView(String id, StatusPengiriman statusSebelumnya, StatusPengiriman statusBaru,
        OffsetDateTime tanggalPerubahan, String keterangan, OffsetDateTime createdAt,
        String dilakukanOleh, String namaPelaku, String rolePengubah, String sumber) {
    public static RiwayatView from(RiwayatStatusPengiriman r) {
        return new RiwayatView(r.getId(), r.getStatusSebelumnya(), r.getStatusBaru(),
                r.getTanggalPerubahan(), r.getKeterangan(), r.getCreatedAt(), r.getDilakukanOleh(),
                r.getNamaPelaku(), r.getRolePengubah(), r.getSumber());
    }
}
