package id.ac.ui.cs.apap.simbg3.client;

import static org.junit.jupiter.api.Assertions.*;

import com.sun.net.httpserver.HttpServer;
import id.ac.ui.cs.apap.simbg3.api.ApiException;
import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.client.JdkClientHttpRequestFactory;

class RestMbg2ClientTest {
    private HttpServer server;
    private final AtomicReference<String> request = new AtomicReference<>();
    private final AtomicReference<String> apiKey = new AtomicReference<>();
    private final AtomicReference<String> response = new AtomicReference<>();
    private final AtomicInteger responseStatus = new AtomicInteger(200);
    private RestMbg2Client client;

    @BeforeEach
    void startServer() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            request.set(exchange.getRequestURI().toString());
            apiKey.set(exchange.getRequestHeaders().getFirst("X-API-KEY"));
            byte[] body = response.get().getBytes(java.nio.charset.StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(responseStatus.get(), body.length);
            try (var output = exchange.getResponseBody()) { output.write(body); }
        });
        server.start();
        client = new RestMbg2Client("http://127.0.0.1:" + server.getAddress().getPort(), "test-key",
                new JdkClientHttpRequestFactory(HttpClient.newBuilder()
                        .connectTimeout(Duration.ofSeconds(2)).build()));
    }

    @AfterEach
    void stopServer() { server.stop(0); }

    @Test
    void fetchesSchoolsWithOptionalIncrementalCursorAndApiKey() {
        response.set("{\"status\":200,\"message\":\"ok\",\"timestamp\":\"2026-11-25T10:00:00+07:00\",\"data\":[{\"id\":\"SKL0001\"}]}");
        var schools = client.getSchools(OffsetDateTime.parse("2026-11-24T12:00:00+07:00"));
        assertEquals("SKL0001", schools.getFirst().get("id"));
        assertTrue(request.get().contains("updatedSince=2026-11-24T12:00+07:00"), request.get());
        assertEquals("test-key", apiKey.get());

        client.getSchools(null);
        assertFalse(request.get().contains("updatedSince"));
    }

    @Test
    void fetchesRecipientSummaryAndMapsNullDataToUnavailable() {
        response.set("{\"status\":200,\"message\":\"ok\",\"timestamp\":\"2026-11-25T10:00:00+07:00\",\"data\":{\"jumlahPenerimaAktif\":80}}");
        assertEquals(80, client.getActiveRecipientSummary("SKL0001").get("jumlahPenerimaAktif"));
        assertTrue(request.get().contains("sekolahId=SKL0001"));

        response.set("{\"status\":200,\"message\":\"ok\",\"timestamp\":\"2026-11-25T10:00:00+07:00\",\"data\":null}");
        ApiException error = assertThrows(ApiException.class, () -> client.getActiveRecipientSummary("SKL0001"));
        assertEquals(503, error.status().value());
        assertEquals("Layanan MBG2 tidak tersedia", error.getMessage());
    }

    @Test
    void emptySchoolResponseAndUnavailableUpstreamAreHandled() {
        response.set("{\"status\":200,\"message\":\"ok\",\"timestamp\":\"2026-11-25T10:00:00+07:00\",\"data\":null}");
        assertTrue(client.getSchools(null).isEmpty());

        responseStatus.set(503);
        ApiException error = assertThrows(ApiException.class, () -> client.getSchools(null));
        assertEquals(503, error.status().value());
        assertEquals("Layanan MBG2 tidak tersedia", error.getMessage());
    }
}
