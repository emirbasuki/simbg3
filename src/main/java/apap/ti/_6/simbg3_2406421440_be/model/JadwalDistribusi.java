package apap.ti._6.simbg3_2406421440_be.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;

@Entity @Table(name="jadwal_distribusi", indexes=@Index(columnList="tanggal_distribusi")) @Getter @Setter @NoArgsConstructor
public class JadwalDistribusi {
    @Id @Column(length=7) private String id;
    @ManyToOne(optional=false, fetch=FetchType.LAZY) @JoinColumn(name="dapur_id", nullable=false, updatable=false) private Dapur dapur;
    @Column(name="tanggal_distribusi", nullable=false, updatable=false) private LocalDate tanggalDistribusi;
    @Column(nullable=false) private Integer totalPorsiTersedia;
    @Column(nullable=false) private Integer totalPorsiDialokasikan=0;
    @Enumerated(EnumType.STRING) @Column(nullable=false) private StatusJadwal status=StatusJadwal.DRAF;
    private String alasanPembatalan;
    @Column(nullable=false, updatable=false) private OffsetDateTime createdAt;
    @Column(nullable=false) private OffsetDateTime updatedAt;
    @PrePersist void onCreate(){ createdAt=updatedAt=OffsetDateTime.now(ZoneId.of("Asia/Jakarta")); }
    @PreUpdate void onUpdate(){ updatedAt=OffsetDateTime.now(ZoneId.of("Asia/Jakarta")); }
}
