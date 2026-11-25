package id.ac.ui.cs.apap.simbg3.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.OffsetDateTime;
import java.time.ZoneId;

@Entity @Table(name="sekolah", uniqueConstraints=@UniqueConstraint(columnNames="npsn")) @Getter @Setter @NoArgsConstructor
public class Sekolah {
    @Id @Column(length=7) private String id;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="dapur_id") private Dapur dapur;
    @Column(unique=true, length=8) private String npsn;
    private String namaSekolah;
    private String jenjang;
    private String alamat;
    private Integer kebutuhanPorsiHarian;
    private String namaKontak;
    private String teleponKontak;
    @Column(length=12) private String operatorSekolahId;
    private OffsetDateTime updatedAtMbg2;
    private OffsetDateTime terakhirSinkronAt;
    @Enumerated(EnumType.STRING) @Column(nullable=false) private StatusSekolah status=StatusSekolah.AKTIF;
    @Column(nullable=false, updatable=false) private OffsetDateTime createdAt;
    @Column(nullable=false) private OffsetDateTime updatedAt;
    @PrePersist void onCreate(){ createdAt=updatedAt=OffsetDateTime.now(ZoneId.of("Asia/Jakarta")); }
    @PreUpdate void onUpdate(){ updatedAt=OffsetDateTime.now(ZoneId.of("Asia/Jakarta")); }
}

