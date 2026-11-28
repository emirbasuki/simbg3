package id.ac.ui.cs.apap.simbg3.security;

import static org.junit.jupiter.api.Assertions.*;
import id.ac.ui.cs.apap.simbg3.api.ApiException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import tools.jackson.databind.ObjectMapper;

class JwtValidatorTest {
    private static final String SECRET = "test-secret-with-more-than-32-bytes";
    private final JwtValidator validator = new JwtValidator(SECRET, new ObjectMapper());

    @Test
    void validatesExpectedClaimsAndKitchenScope() {
        Actor actor = validator.validate(token("KEPALA_SPPG", "DPR0001", Instant.now().plusSeconds(60)));
        assertEquals("usr-1", actor.id());
        assertEquals("kepala", actor.username());
        assertEquals("Kepala Dapur", actor.name());
        assertEquals("DPR0001", actor.dapurId());
    }

    @Test
    void rejectsExpiredOrMalformedToken() {
        assertEquals(HttpStatus.UNAUTHORIZED, assertThrows(ApiException.class,
                () -> validator.validate(token("ADMIN", null, Instant.now().minusSeconds(1)))).status());
        assertEquals(HttpStatus.UNAUTHORIZED, assertThrows(ApiException.class,
                () -> validator.validate("bad.jwt")).status());
        assertEquals(HttpStatus.UNAUTHORIZED, assertThrows(ApiException.class,
                () -> validator.validate("!@!.!@!.!@!")).status());
    }

    @Test
    void kitchenRoleWithoutKitchenIsForbidden() {
        assertEquals(HttpStatus.FORBIDDEN, assertThrows(ApiException.class,
                () -> validator.validate(token("PETUGAS_SPPG", null, Instant.now().plusSeconds(60)))).status());
        assertEquals(HttpStatus.FORBIDDEN, assertThrows(ApiException.class,
                () -> validator.validate(token("KEPALA_SPPG", null, Instant.now().plusSeconds(60)))).status());
    }

    @Test
    void schoolOperatorWithoutSchoolClaimIsAcceptedAndScopedBySubject() {
        Actor actor = validator.validate(token("OPERATOR_SEKOLAH", null, Instant.now().plusSeconds(60)));
        assertEquals("usr-1", actor.id());
        assertNull(actor.sekolahId());
    }

    @Test
    void rejectsTamperedSignatureAndWeakSecret() {
        String signed = token("ADMIN", null, Instant.now().plusSeconds(60));
        String[] parts = signed.split("\\.");
        byte[] signature = Base64.getUrlDecoder().decode(parts[2]);
        signature[0] ^= 0x01;
        String altered = parts[0] + "." + parts[1] + "."
                + Base64.getUrlEncoder().withoutPadding().encodeToString(signature);
        assertEquals(HttpStatus.UNAUTHORIZED, assertThrows(ApiException.class, () -> validator.validate(altered)).status());
        assertThrows(IllegalStateException.class, () -> new JwtValidator("short", new ObjectMapper()));
    }

    private String token(String role, String kitchen, Instant expiry) {
        String header = encode("{\"alg\":\"HS256\",\"typ\":\"JWT\"}");
        String kitchenClaim = kitchen == null ? "" : ",\"dapurId\":\"" + kitchen + "\"";
        String payload = encode("{\"sub\":\"usr-1\",\"username\":\"kepala\",\"nama\":\"Kepala Dapur\","
                + "\"role\":\"" + role + "\",\"exp\":" + expiry.getEpochSecond() + kitchenClaim + "}");
        String input = header + "." + payload;
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return input + "." + Base64.getUrlEncoder().withoutPadding().encodeToString(mac.doFinal(input.getBytes(StandardCharsets.US_ASCII)));
        } catch (Exception exception) { throw new IllegalStateException(exception); }
    }

    private String encode(String json) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(json.getBytes(StandardCharsets.UTF_8));
    }
}
