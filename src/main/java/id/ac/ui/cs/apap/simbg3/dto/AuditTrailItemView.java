package id.ac.ui.cs.apap.simbg3.dto;

import id.ac.ui.cs.apap.simbg3.model.StatusPengiriman;
import java.time.OffsetDateTime;

public record AuditTrailItemView(String id, String pengirimanId, String namaSekolah, String namaDapur,
        StatusPengiriman statusSebelumnya, StatusPengiriman statusBaru, OffsetDateTime tanggalPerubahan,
        String keterangan, String dilakukanOleh, String namaPelaku, String rolePengubah, String sumber) { }
