package id.ac.ui.cs.apap.simbg3.security;

import id.ac.ui.cs.apap.simbg3.api.ApiException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Component
public class ApiKeyInterceptor implements HandlerInterceptor {
    private final byte[] apiKey;
    public ApiKeyInterceptor(@Value("${app.security.api-key}") String apiKey) {
        this.apiKey = apiKey.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) return true;
        String supplied = request.getHeader("X-API-KEY");
        boolean valid = apiKey.length > 0 && supplied != null && !supplied.isBlank() && MessageDigest.isEqual(apiKey,
                supplied.getBytes(StandardCharsets.UTF_8));
        if (!valid) throw new ApiException(HttpStatus.UNAUTHORIZED, "Unauthorized");
        return true;
    }
}
