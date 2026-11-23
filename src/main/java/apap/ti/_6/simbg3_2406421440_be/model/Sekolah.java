package apap.ti._6.simbg3_2406421440_be.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.OffsetDateTime;
import java.time.ZoneId;

@Entity @Table(name="sekolah", uniqueConstraints=@UniqueConstraint(columnNames="npsn")) @Getter @Setter @NoArgsConstructor
public class Sekolah {
    @Id @Column(length=7) private String id;
    @ManyToOne(optional=false, fetch=FetchType.LAZY) @JoinColumn(name="dapur_id", nullable=false) private Dapur dapur;
    @Column(nullable=false, unique=true, length=8) private String npsn;
    @Column(nullable=false) private String namaSekolah;
    @Column(nullable=false) private String jenjang;
    @Column(nullable=false) private String alamat;
    @Column(nullable=false) private Integer kebutuhanPorsiHarian;
    @Column(nullable=false) private String namaKontak;
    @Column(nullable=false) private String teleponKontak;
    @Enumerated(EnumType.STRING) @Column(nullable=false) private StatusSekolah status=StatusSekolah.AKTIF;
    @Column(nullable=false, updatable=false) private OffsetDateTime createdAt;
    @Column(nullable=false) private OffsetDateTime updatedAt;
    @PrePersist void onCreate(){ createdAt=updatedAt=OffsetDateTime.now(ZoneId.of("Asia/Jakarta")); }
    @PreUpdate void onUpdate(){ updatedAt=OffsetDateTime.now(ZoneId.of("Asia/Jakarta")); }
}
