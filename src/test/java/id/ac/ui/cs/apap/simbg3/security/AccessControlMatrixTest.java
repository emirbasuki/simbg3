package id.ac.ui.cs.apap.simbg3.security;

import static org.mockito.Mockito.mock;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import id.ac.ui.cs.apap.simbg3.controller.HomeController;
import id.ac.ui.cs.apap.simbg3.controller.JadwalController;
import id.ac.ui.cs.apap.simbg3.exception.ApiExceptionHandler;
import id.ac.ui.cs.apap.simbg3.service.AlokasiService;
import id.ac.ui.cs.apap.simbg3.service.DistributionReportService;
import id.ac.ui.cs.apap.simbg3.service.HomeService;
import id.ac.ui.cs.apap.simbg3.service.JadwalService;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import tools.jackson.databind.ObjectMapper;

/**
 * Security testing: matriks akses per role pada endpoint jadwal, lewat rantai interceptor JWT dan role
 * yang sama dengan runtime. Memastikan 401 tanpa/dengan token tidak sah dan 403 untuk role yang salah.
 */
class AccessControlMatrixTest {
    private static final String SECRET = "test-secret-with-more-than-32-bytes";
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        JwtValidator validator = new JwtValidator(SECRET, new ObjectMapper());
        JadwalController controller = new JadwalController(mock(JadwalService.class),
                mock(DistributionReportService.class), mock(AlokasiService.class));
        HomeController home = new HomeController(mock(HomeService.class));
        mvc = MockMvcBuilders.standaloneSetup(controller, home)
                .setControllerAdvice(new ApiExceptionHandler())
                .addInterceptors(new JwtInterceptor(validator), new RoleAuthorizationInterceptor())
                .build();
    }

    @Test
    void requestWithoutTokenIsUnauthorized() throws Exception {
        mvc.perform(get("/api/jadwal")).andExpect(status().isUnauthorized());
    }

    @Test
    void malformedAndExpiredTokensAreUnauthorized() throws Exception {
        mvc.perform(get("/api/jadwal").header("Authorization", "Bearer bad.jwt"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/jadwal").header("Authorization", bearer("ADMIN", null, Instant.now().minusSeconds(5))))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/jadwal").header("Authorization", "Basic abc"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tamperedSignatureIsUnauthorized() throws Exception {
        String token = bearer("ADMIN", null, Instant.now().plusSeconds(60));
        mvc.perform(get("/api/jadwal").header("Authorization", token.substring(0, token.length() - 2) + "xx"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void nutritionistHasNoAccessToAnyEndpoint() throws Exception {
        mvc.perform(get("/api/jadwal").header("Authorization", bearer("AHLI_GIZI", "DPR0001", future())))
                .andExpect(status().isForbidden());
    }

    @Test
    void schoolOperatorCannotListSchedules() throws Exception {
        mvc.perform(get("/api/jadwal").header("Authorization", bearer("OPERATOR_SEKOLAH", null, future())))
                .andExpect(status().isForbidden());
    }

    // Endpoint tanpa parameter dipakai agar tes tidak bergantung pada flag -parameters compiler.
    @Test
    void permittedRolesCanOpenHome() throws Exception {
        mvc.perform(get("/api/home").header("Authorization", bearer("PETUGAS_SPPG", "DPR0001", future())))
                .andExpect(status().isOk());
        mvc.perform(get("/api/home").header("Authorization", bearer("OPERATOR_SEKOLAH", null, future())))
                .andExpect(status().isOk());
    }

    @ParameterizedTest
    @CsvSource({
            "KEPALA_SPPG,POST,/api/jadwal/create",
            "ADMIN,POST,/api/jadwal/create",
            "OPERATOR_SEKOLAH,POST,/api/jadwal/create",
            "KOORDINATOR_BGN,PUT,/api/jadwal/update",
            "PETUGAS_SPPG,PUT,/api/jadwal/JDL0001/finalisasi",
            "ADMIN,PUT,/api/jadwal/JDL0001/finalisasi"
    })
    void roleOutsideAllowedSetIsForbidden(String role, String method, String path) throws Exception {
        String kitchen = role.equals("KEPALA_SPPG") || role.equals("PETUGAS_SPPG") ? "DPR0001" : null;
        var request = switch (method) {
            case "POST" -> post(path);
            default -> put(path);
        };
        mvc.perform(request.contentType(MediaType.APPLICATION_JSON).content("{}")
                        .header("Authorization", bearer(role, kitchen, future())))
                .andExpect(status().isForbidden());
    }

    private static Instant future() {
        return Instant.now().plusSeconds(300);
    }

    private static String bearer(String role, String kitchen, Instant expiry) {
        String header = encode("{\"alg\":\"HS256\",\"typ\":\"JWT\"}");
        String kitchenClaim = kitchen == null ? "" : ",\"dapurId\":\"" + kitchen + "\"";
        String payload = encode("{\"sub\":\"usr-1\",\"username\":\"tester\",\"nama\":\"Tester\",\"role\":\""
                + role + "\",\"exp\":" + expiry.getEpochSecond() + kitchenClaim + "}");
        String input = header + "." + payload;
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] signature = mac.doFinal(input.getBytes(StandardCharsets.US_ASCII));
            return "Bearer " + input + "." + Base64.getUrlEncoder().withoutPadding().encodeToString(signature);
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }

    private static String encode(String json) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(json.getBytes(StandardCharsets.UTF_8));
    }
}
