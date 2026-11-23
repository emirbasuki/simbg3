package apap.ti._6.simbg3_2406421440_be.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.OffsetDateTime;
import java.time.ZoneId;

@Entity @Table(name="kurir", uniqueConstraints=@UniqueConstraint(columnNames="platNomor")) @Getter @Setter @NoArgsConstructor
public class Kurir {
    @Id @Column(length=6) private String id;
    @Column(nullable=false) private String nama;
    @Column(nullable=false) private String telepon;
    @Column(nullable=false) private String jenisKendaraan;
    @Column(nullable=false, unique=true) private String platNomor;
    @Column(nullable=false, updatable=false) private OffsetDateTime createdAt;
    @Column(nullable=false) private OffsetDateTime updatedAt;
    @PrePersist void onCreate(){ createdAt=updatedAt=OffsetDateTime.now(ZoneId.of("Asia/Jakarta")); }
    @PreUpdate void onUpdate(){ updatedAt=OffsetDateTime.now(ZoneId.of("Asia/Jakarta")); }
}
