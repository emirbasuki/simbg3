package id.ac.ui.cs.apap.simbg3.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.OffsetDateTime;
import java.time.ZoneId;

@Entity @Table(name="pengiriman", indexes={@Index(columnList="jadwal_id"),@Index(columnList="sekolah_id")}) @Getter @Setter @NoArgsConstructor
public class Pengiriman {
    @Id @Column(length=7) private String id;
    @ManyToOne(optional=false, fetch=FetchType.LAZY) @JoinColumn(name="jadwal_id", nullable=false) private JadwalDistribusi jadwal;
    @ManyToOne(optional=false, fetch=FetchType.LAZY) @JoinColumn(name="sekolah_id", nullable=false) private Sekolah sekolah;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="kurir_id") private Kurir kurir;
    @Column(length=12) private String dapurId;
    @Column(length=200) private String namaDapur;
    @Column(length=12) private String menuSiklusId;
    @Column(nullable=false) private Integer kebutuhanPorsi;
    @Column(nullable=false) private Integer jumlahPorsiDikirim;
    @Enumerated(EnumType.STRING) @Column(nullable=false) private StatusPengiriman status=StatusPengiriman.DIJADWALKAN;
    @Column(length=6) private String kodeKonfirmasi;
    private OffsetDateTime waktuBerangkat;
    private OffsetDateTime batasWaktuTiba;
    private OffsetDateTime waktuDiterima;
    private Integer jumlahPorsiDiterima;
    @Enumerated(EnumType.STRING) private KondisiPenerimaan kondisiPenerimaan;
    private String namaPenerimaSekolah;
    @Column(length=1000) private String catatanPenerimaan;
    @Column(nullable=false, updatable=false) private OffsetDateTime createdAt;
    @Column(nullable=false) private OffsetDateTime updatedAt;
    @PrePersist void onCreate(){ createdAt=updatedAt=OffsetDateTime.now(ZoneId.of("Asia/Jakarta")); }
    @PreUpdate void onUpdate(){ updatedAt=OffsetDateTime.now(ZoneId.of("Asia/Jakarta")); }
}

