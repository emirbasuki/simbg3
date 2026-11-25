package id.ac.ui.cs.apap.simbg3.dto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.OffsetDateTime;
public record KonfirmasiPayload(@NotBlank String id,@NotBlank String kodeKonfirmasi,@NotNull OffsetDateTime waktuDiterima,String jenisKonfirmasi,Integer jumlahPorsiDiterima,String kondisiPenerimaan,String namaPenerimaSekolah,String catatanPenerimaan) {}

