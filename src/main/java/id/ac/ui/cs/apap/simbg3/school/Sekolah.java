package id.ac.ui.cs.apap.simbg3.school;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.OffsetDateTime;

@Entity
@Table(name = "sekolah")
public class Sekolah {
    @Id @Column(length = 12, nullable = false, updatable = false)
    private String id;
    private String npsn;
    @Column(nullable = false) private String namaSekolah;
    private String jenjang;
    private String alamat;
    @Column(nullable = false) private String status;
    private String operatorSekolahId;
    private OffsetDateTime updatedAtMbg2;
    private String dapurId;
    private Integer kebutuhanPorsiHarian;
    private String namaKontak;
    private String teleponKontak;

    protected Sekolah() { }
    public Sekolah(String id) { this.id = id; }

    public void syncIdentity(String npsn, String namaSekolah, String jenjang, String alamat,
                             String status, String operatorSekolahId, OffsetDateTime updatedAtMbg2) {
        this.npsn = npsn;
        this.namaSekolah = namaSekolah;
        this.jenjang = jenjang;
        this.alamat = alamat;
        this.status = status;
        this.operatorSekolahId = operatorSekolahId;
        this.updatedAtMbg2 = updatedAtMbg2;
    }

    public void assign(String dapurId, Integer kebutuhan, String namaKontak, String teleponKontak) {
        this.dapurId = dapurId;
        this.kebutuhanPorsiHarian = kebutuhan;
        this.namaKontak = namaKontak;
        this.teleponKontak = teleponKontak;
    }

    public String getId() { return id; }
    public String getNpsn() { return npsn; }
    public String getNamaSekolah() { return namaSekolah; }
    public String getJenjang() { return jenjang; }
    public String getAlamat() { return alamat; }
    public String getStatus() { return status; }
    public String getOperatorSekolahId() { return operatorSekolahId; }
    public OffsetDateTime getUpdatedAtMbg2() { return updatedAtMbg2; }
    public String getDapurId() { return dapurId; }
    public Integer getKebutuhanPorsiHarian() { return kebutuhanPorsiHarian; }
    public String getNamaKontak() { return namaKontak; }
    public String getTeleponKontak() { return teleponKontak; }
}
