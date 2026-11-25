package id.ac.ui.cs.apap.simbg3.client;

import static org.junit.jupiter.api.Assertions.*;

import com.sun.net.httpserver.HttpServer;
import id.ac.ui.cs.apap.simbg3.api.ApiException;
import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.time.Duration;
import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.client.JdkClientHttpRequestFactory;

class RestMbg1ClientTest {
    private HttpServer server;
    private AtomicReference<String> request = new AtomicReference<>();
    private AtomicReference<String> apiKey = new AtomicReference<>();
    private AtomicReference<String> response = new AtomicReference<>();
    private AtomicInteger responseStatus = new AtomicInteger(200);
    private RestMbg1Client client;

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
        client = new RestMbg1Client("http://127.0.0.1:" + server.getAddress().getPort(), "test-key",
                new JdkClientHttpRequestFactory(HttpClient.newBuilder()
                        .connectTimeout(Duration.ofSeconds(2)).build()));
    }

    @AfterEach
    void stopServer() { server.stop(0); }

    @Test
    void requestsApprovedMenusWithRequiredFiltersAndApiKey() {
        response.set("{\"status\":200,\"message\":\"ok\",\"timestamp\":\"2026-11-25T10:00:00+07:00\",\"data\":[{\"id\":\"MNS0001\"}]}");

        var menus = client.getApprovedMenus("SKL0001", "SD", LocalDate.of(2026, 11, 26));

        assertEquals("MNS0001", menus.getFirst().get("id"));
        assertTrue(request.get().contains("sekolahId=SKL0001"));
        assertTrue(request.get().contains("tanggal=2026-11-26"));
        assertTrue(request.get().contains("jenjang=SD"));
        assertTrue(request.get().contains("status=DISETUJUI"));
        assertEquals("test-key", apiKey.get());
    }

    @Test
    void nullResponseDataReturnsEmptyList() {
        response.set("{\"status\":200,\"message\":\"ok\",\"timestamp\":\"2026-11-25T10:00:00+07:00\",\"data\":null}");
        assertTrue(client.getApprovedMenus("SKL0001", "SD", LocalDate.now()).isEmpty());
    }

    @Test
    void upstreamFailureMapsToServiceUnavailable() {
        responseStatus.set(503);
        response.set("{\"status\":503,\"message\":\"down\",\"timestamp\":\"2026-11-25T10:00:00+07:00\",\"data\":null}");
        ApiException error = assertThrows(ApiException.class,
                () -> client.getApprovedMenus("SKL0001", "SD", LocalDate.now()));
        assertEquals(503, error.status().value());
        assertEquals("Layanan MBG1 tidak tersedia", error.getMessage());
    }
}
