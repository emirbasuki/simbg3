package id.ac.ui.cs.apap.simbg3.security;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import id.ac.ui.cs.apap.simbg3.api.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;

@Component
public class JwtValidator {
    private static final String UNAUTHORIZED = "Unauthorized. silakan login terlebih dahulu";
    private final byte[] secret;
    private final ObjectMapper objectMapper;

    public JwtValidator(@Value("${app.security.jwt-secret}") String secret, ObjectMapper objectMapper) {
        if (secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("JWT_SECRET harus memiliki minimal 32 byte");
        }
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
        this.objectMapper = objectMapper;
    }

    public Actor validate(String token) {
        try {
            String[] parts = token.split("\\.");
            if (parts.length != 3) throw unauthorized();
            Map<String, Object> header = decode(parts[0]);
            if (!"HS256".equals(header.get("alg"))) throw unauthorized();
            byte[] expected = sign(parts[0] + "." + parts[1]);
            byte[] actual = Base64.getUrlDecoder().decode(parts[2]);
            if (!MessageDigest.isEqual(expected, actual)) throw unauthorized();
            Map<String, Object> claims = decode(parts[1]);
            Object exp = claims.get("exp");
            if (!(exp instanceof Number number) || Instant.now().getEpochSecond() >= number.longValue()) {
                throw unauthorized();
            }
            String id = stringClaim(claims, "sub");
            String username = stringClaim(claims, "username");
            String name = stringClaim(claims, "nama");
            String role = stringClaim(claims, "role");
            String dapurId = claims.get("dapurId") instanceof String value ? value : null;
            String sekolahId = claims.get("sekolahId") instanceof String value ? value : null;
            if (("KEPALA_SPPG".equals(role) || "PETUGAS_SPPG".equals(role))
                    && (dapurId == null || dapurId.isBlank())) throw forbidden();
            if ("OPERATOR_SEKOLAH".equals(role) && (sekolahId == null || sekolahId.isBlank())) throw forbidden();
            return new Actor(id, username, name, role, dapurId, sekolahId);
        } catch (ApiException exception) {
            throw exception;
        } catch (Exception exception) {
            throw unauthorized();
        }
    }

    private Map<String, Object> decode(String value) throws Exception {
        return objectMapper.readValue(Base64.getUrlDecoder().decode(value), new TypeReference<>() { });
    }

    private byte[] sign(String value) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret, "HmacSHA256"));
        return mac.doFinal(value.getBytes(StandardCharsets.US_ASCII));
    }

    private String stringClaim(Map<String, Object> claims, String key) {
        Object value = claims.get(key);
        if (!(value instanceof String text) || text.isBlank()) throw unauthorized();
        return text;
    }

    private ApiException unauthorized() { return new ApiException(HttpStatus.UNAUTHORIZED, UNAUTHORIZED); }
    private ApiException forbidden() {
        return new ApiException(HttpStatus.FORBIDDEN, "Anda tidak memiliki akses ke resource ini.");
    }
}
