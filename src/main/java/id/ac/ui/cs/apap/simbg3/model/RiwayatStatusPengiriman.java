package id.ac.ui.cs.apap.simbg3.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.OffsetDateTime;
import java.time.ZoneId;

@Entity @Table(name="riwayat_status_pengiriman", indexes=@Index(columnList="pengiriman_id, tanggal_perubahan")) @Getter @Setter @NoArgsConstructor
public class RiwayatStatusPengiriman {
    @Id @Column(length=7) private String id;
    @ManyToOne(optional=false, fetch=FetchType.LAZY) @JoinColumn(name="pengiriman_id", nullable=false, updatable=false) private Pengiriman pengiriman;
    @Enumerated(EnumType.STRING) private StatusPengiriman statusSebelumnya;
    @Enumerated(EnumType.STRING) @Column(nullable=false) private StatusPengiriman statusBaru;
    @Column(nullable=false, updatable=false) private OffsetDateTime tanggalPerubahan;
    @Column(length=1000) private String keterangan;
    @Column(length=16) private String dilakukanOleh;
    @Column(length=120) private String namaPelaku;
    @Column(name="role_pengubah", length=32) private String rolePengubah;
    @Column(length=16) private String sumber="MANUAL";
    @Column(nullable=false, updatable=false) private OffsetDateTime createdAt;
    @PrePersist void onCreate(){ createdAt=tanggalPerubahan=OffsetDateTime.now(ZoneId.of("Asia/Jakarta")); }
}

