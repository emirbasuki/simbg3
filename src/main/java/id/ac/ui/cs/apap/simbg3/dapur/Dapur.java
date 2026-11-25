package id.ac.ui.cs.apap.simbg3.dapur;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

import java.time.OffsetDateTime;

@Entity
@Table(name = "dapur")
public class Dapur {
    @Id
    @Column(length = 12, nullable = false, updatable = false)
    private String id;
    @NotBlank
    @Column(nullable = false)
    private String namaDapur;
    @NotBlank
    @Column(nullable = false)
    private String alamat;
    @Positive
    @Column(nullable = false)
    private Integer kapasitasProduksiHarian;
    @Column(nullable = false, length = 16)
    private String status = "AKTIF";
    @Column(nullable = false)
    private OffsetDateTime updatedAt;

    protected Dapur() { }

    public Dapur(String id, String namaDapur, String alamat, Integer kapasitasProduksiHarian) {
        this.id = id;
        this.namaDapur = namaDapur;
        this.alamat = alamat;
        this.kapasitasProduksiHarian = kapasitasProduksiHarian;
    }

    @PrePersist @PreUpdate
    void touch() { updatedAt = OffsetDateTime.now(); }

    public String getId() { return id; }
    public String getNamaDapur() { return namaDapur; }
    public String getAlamat() { return alamat; }
    public Integer getKapasitasProduksiHarian() { return kapasitasProduksiHarian; }
    public String getStatus() { return status; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void update(String namaDapur, String alamat, Integer kapasitas) {
        this.namaDapur = namaDapur;
        this.alamat = alamat;
        this.kapasitasProduksiHarian = kapasitas;
    }
    public void deactivate() { this.status = "NONAKTIF"; }
}
