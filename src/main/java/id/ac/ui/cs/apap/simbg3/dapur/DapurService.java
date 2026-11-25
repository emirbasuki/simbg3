package id.ac.ui.cs.apap.simbg3.dapur;

import id.ac.ui.cs.apap.simbg3.api.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Service
@Transactional
public class DapurService {
    private final DapurRepository repository;
    public DapurService(DapurRepository repository) { this.repository = repository; }

    @Transactional(readOnly = true)
    public List<Dapur> findAll(boolean activeOnly) {
        return repository.findAll().stream()
                .filter(d -> !activeOnly || "AKTIF".equals(d.getStatus()))
                .sorted(Comparator.comparing(Dapur::getId)).toList();
    }

    @Transactional(readOnly = true)
    public Dapur findById(String id) {
        return repository.findById(id).orElseThrow(() ->
                new ApiException(HttpStatus.NOT_FOUND, "Dapur tidak ditemukan"));
    }

    public Dapur create(DapurRequest request) {
        if (request.kapasitasProduksiHarian() == null || request.kapasitasProduksiHarian() <= 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Kapasitas produksi harian harus lebih dari 0");
        }
        String id = request.id() == null || request.id().isBlank()
                ? nextId() : request.id();
        if (repository.existsById(id)) throw new ApiException(HttpStatus.CONFLICT, "ID dapur sudah digunakan");
        return repository.save(new Dapur(id, request.namaDapur(), request.alamat(),
                request.kapasitasProduksiHarian()));
    }

    public Dapur update(DapurRequest request) {
        Dapur dapur = findById(request.id());
        if (request.kapasitasProduksiHarian() == null || request.kapasitasProduksiHarian() <= 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Kapasitas produksi harian harus lebih dari 0");
        }
        dapur.update(request.namaDapur(), request.alamat(), request.kapasitasProduksiHarian());
        return repository.save(dapur);
    }

    public Dapur deactivate(String id) {
        Dapur dapur = findById(id);
        dapur.deactivate();
        return repository.save(dapur);
    }

    private String nextId() {
        int next = repository.findAll().stream().map(Dapur::getId)
                .filter(id -> id.matches("DPR\\d{4}"))
                .mapToInt(id -> Integer.parseInt(id.substring(3))).max().orElse(0) + 1;
        if (next > 9999) throw new ApiException(HttpStatus.CONFLICT, "Nomor ID dapur telah habis");
        return "DPR%04d".formatted(next);
    }
}
