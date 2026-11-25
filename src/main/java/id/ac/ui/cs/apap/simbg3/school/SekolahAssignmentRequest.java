package id.ac.ui.cs.apap.simbg3.school;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

public record SekolahAssignmentRequest(@NotBlank String id, @NotBlank String dapurId,
                                      @Positive Integer kebutuhanPorsiHarian,
                                      String namaKontak, String teleponKontak) { }
