package apap.ti._6.simbg3_2406421440_be.dto;
import apap.ti._6.simbg3_2406421440_be.model.*;
import java.time.OffsetDateTime;
public record RiwayatView(String id,StatusPengiriman statusSebelumnya,StatusPengiriman statusBaru,OffsetDateTime tanggalPerubahan,String keterangan,OffsetDateTime createdAt){public static RiwayatView from(RiwayatStatusPengiriman r){return new RiwayatView(r.getId(),r.getStatusSebelumnya(),r.getStatusBaru(),r.getTanggalPerubahan(),r.getKeterangan(),r.getCreatedAt());}}
