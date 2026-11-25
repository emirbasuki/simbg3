package id.ac.ui.cs.apap.simbg3.client;

import id.ac.ui.cs.apap.simbg3.dto.DapurView;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class Mbg4Notifier {
    private static final Logger log = LoggerFactory.getLogger(Mbg4Notifier.class);
    private final String baseUrl;
    private final String apiKey;
    private final JdkClientHttpRequestFactory factory;

    public Mbg4Notifier(@Value("${app.clients.mbg4-base-url:}") String baseUrl,
            @Value("${app.security.api-key}") String apiKey, JdkClientHttpRequestFactory factory) {
        this.baseUrl = baseUrl;
        this.apiKey = apiKey;
        this.factory = factory;
    }

    public void notifyChanged(DapurView dapur) {
        if (baseUrl == null || baseUrl.isBlank()) return;
        try {
            RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build().post()
                    .uri("/api/internal/sync/dapur").header("X-API-KEY", apiKey).body(dapur).retrieve().toBodilessEntity();
        } catch (Exception exception) {
            log.warn("Notifikasi perubahan Dapur ke MBG4 gagal untuk {}", dapur.id(), exception);
        }
    }
}
