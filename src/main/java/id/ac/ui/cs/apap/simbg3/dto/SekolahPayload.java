package id.ac.ui.cs.apap.simbg3.dto;
import jakarta.validation.constraints.*;
public record SekolahPayload(@NotBlank String dapurId, @NotBlank @Pattern(regexp="[0-9]{8}",message="harus 8 digit angka") String npsn,
    @NotBlank String namaSekolah,@NotBlank @Pattern(regexp="SD|SMP|SMA/SMK") String jenjang,@NotBlank String alamat,
    @NotNull @Positive Integer kebutuhanPorsiHarian,@NotBlank String namaKontak,@NotBlank String teleponKontak) {}

