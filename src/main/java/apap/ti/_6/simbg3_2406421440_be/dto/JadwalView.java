package apap.ti._6.simbg3_2406421440_be.dto;
import apap.ti._6.simbg3_2406421440_be.model.*;
import java.time.*;
public record JadwalView(String id,DapurView dapur,LocalDate tanggalDistribusi,Integer totalPorsiTersedia,Integer totalPorsiDialokasikan,StatusJadwal status,String alasanPembatalan,OffsetDateTime createdAt,OffsetDateTime updatedAt) {
 public static JadwalView from(JadwalDistribusi j){return new JadwalView(j.getId(),DapurView.from(j.getDapur()),j.getTanggalDistribusi(),j.getTotalPorsiTersedia(),j.getTotalPorsiDialokasikan(),j.getStatus(),j.getAlasanPembatalan(),j.getCreatedAt(),j.getUpdatedAt());}
}
