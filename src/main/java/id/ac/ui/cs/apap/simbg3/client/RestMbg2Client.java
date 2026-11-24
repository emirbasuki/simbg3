package id.ac.ui.cs.apap.simbg3.client;

import id.ac.ui.cs.apap.simbg3.api.ApiException;
import id.ac.ui.cs.apap.simbg3.api.BaseResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

@Component
public class RestMbg2Client implements Mbg2Client {
    private static final ParameterizedTypeReference<BaseResponse<List<Map<String, Object>>>> LIST_TYPE =
            new ParameterizedTypeReference<>() { };
    private static final ParameterizedTypeReference<BaseResponse<Map<String, Object>>> MAP_TYPE =
            new ParameterizedTypeReference<>() { };
    private final RestClient client;
    private final String apiKey;

    public RestMbg2Client(@Value("${app.clients.mbg2-base-url}") String baseUrl,
                          @Value("${app.security.api-key}") String apiKey,
                          JdkClientHttpRequestFactory factory) {
        this.client = RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
        this.apiKey = apiKey;
    }

    @Override
    public List<Map<String, Object>> getSchools(OffsetDateTime updatedSince) {
        try {
            BaseResponse<List<Map<String, Object>>> response = client.get()
                    .uri(builder -> {
                        var uri = builder.path("/api/internal/sekolah");
                        if (updatedSince != null) uri.queryParam("updatedSince", updatedSince);
                        return uri.build();
                    })
                    .header("X-API-KEY", apiKey).retrieve().body(LIST_TYPE);
            if (response == null || response.data() == null) return List.of();
            return response.data();
        } catch (Exception exception) {
            throw unavailable();
        }
    }

    @Override
    public Map<String, Object> getActiveRecipientSummary(String schoolId) {
        try {
            BaseResponse<Map<String, Object>> response = client.get()
                    .uri(builder -> builder.path("/api/internal/penerima/rekap")
                            .queryParam("sekolahId", schoolId).build())
                    .header("X-API-KEY", apiKey).retrieve().body(MAP_TYPE);
            if (response == null || response.data() == null) throw unavailable();
            return response.data();
        } catch (Exception exception) {
            throw unavailable();
        }
    }

    private ApiException unavailable() {
        return new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Layanan sekolah tidak tersedia");
    }
}
