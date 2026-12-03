package id.ac.ui.cs.apap.simbg3.api;

import org.springframework.http.HttpStatus;

public class ApiException extends RuntimeException {
    private final HttpStatus status;

    public ApiException(HttpStatus status, String message) {
        // Exception ini dipakai sebagai alur kontrol (401/403/404/409), jadi stack trace tidak diperlukan
        // dan mahal dibuat pada setiap request yang ditolak (temuan profiling JFR).
        super(message, null, false, false);
        this.status = status;
    }

    public HttpStatus status() {
        return status;
    }
}
