package id.ac.ui.cs.apap.simbg3.client;

import id.ac.ui.cs.apap.simbg3.api.BaseResponse;
import id.ac.ui.cs.apap.simbg3.api.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Component
public class RestMbg1Client implements Mbg1Client {
    private static final ParameterizedTypeReference<BaseResponse<List<Map<String, Object>>>> LIST_TYPE =
            new ParameterizedTypeReference<>() { };
    private final RestClient client;
    private final String apiKey;

    public RestMbg1Client(@Value("${app.clients.mbg1-base-url}") String baseUrl,
                          @Value("${app.security.api-key}") String apiKey,
                          JdkClientHttpRequestFactory factory) {
        this.client = RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
        this.apiKey = apiKey;
    }

    @Override
    public List<Map<String, Object>> getApprovedMenus(String schoolId, String schoolLevel, LocalDate distributionDate) {
        try {
            BaseResponse<List<Map<String, Object>>> response = client.get()
                    .uri(builder -> builder.path("/api/internal/menu-siklus")
                            .queryParam("sekolahId", schoolId)
                            .queryParam("jenjang", schoolLevel)
                            .queryParam("tanggal", distributionDate)
                            .queryParam("status", "DISETUJUI").build())
                    .header("X-API-KEY", apiKey).retrieve().body(LIST_TYPE);
            return response == null || response.data() == null ? List.of() : response.data();
        } catch (Exception exception) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Layanan MBG1 tidak tersedia");
        }
    }
}
