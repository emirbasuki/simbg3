package id.ac.ui.cs.apap.simbg3.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.OffsetDateTime;
import java.time.ZoneId;

@Entity @Table(name="dapur") @Getter @Setter @NoArgsConstructor
public class Dapur {
    @Id @Column(length=7) private String id;
    @Column(nullable=false) private String namaDapur;
    @Column(nullable=false) private String alamat;
    @Column(nullable=false) private String wilayah;
    @Column(nullable=false) private Integer kapasitasProduksiHarian;
    @Column(nullable=false) private String namaPenanggungJawab;
    @Column(nullable=false) private String telepon;
    @Column(nullable=false, length=16) private String status="AKTIF";
    @Column(nullable=false, updatable=false) private OffsetDateTime createdAt;
    @Column(nullable=false) private OffsetDateTime updatedAt;
    @PrePersist void onCreate(){ createdAt=updatedAt=OffsetDateTime.now(ZoneId.of("Asia/Jakarta")); }
    @PreUpdate void onUpdate(){ updatedAt=OffsetDateTime.now(ZoneId.of("Asia/Jakarta")); }
}

